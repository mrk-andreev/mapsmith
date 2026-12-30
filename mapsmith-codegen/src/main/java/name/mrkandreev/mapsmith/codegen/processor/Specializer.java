package name.mrkandreev.mapsmith.codegen.processor;

import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.ArrayAccessTree;
import com.sun.source.tree.ArrayTypeTree;
import com.sun.source.tree.AssignmentTree;
import com.sun.source.tree.BinaryTree;
import com.sun.source.tree.BlockTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ConditionalExpressionTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.IfTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.InstanceOfTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MemberReferenceTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModifiersTree;
import com.sun.source.tree.NewArrayTree;
import com.sun.source.tree.ParameterizedTypeTree;
import com.sun.source.tree.ParenthesizedTree;
import com.sun.source.tree.StatementTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.TypeCastTree;
import com.sun.source.tree.TypeParameterTree;
import com.sun.source.tree.UnaryTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.tree.WildcardTree;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.lang.model.element.Modifier;
import javax.tools.Diagnostic;
import name.mrkandreev.mapsmith.codegen.Primitive.Kind;

/** Rewrites one template compilation unit into one {@code (K, V)} specialization. */
// Trees are compared by identity on purpose: a node is either the template declaration or not.
@SuppressWarnings("ReferenceEquality")
final class Specializer extends TreePathScanner<Void, Void> {
  static final String CODEGEN_PACKAGE = "name.mrkandreev.mapsmith.codegen.";
  static final String PROCESSOR_NAME = PrimitiveProcessor.class.getName();
  static final String KEY_VARIABLE = "K";
  static final String VALUE_VARIABLE = "V";

  private static final Pattern CODEGEN_ANNOTATION =
      Pattern.compile("(" + Pattern.quote(CODEGEN_PACKAGE) + ")?Primitive\\.(Template|Style|Only)");
  private static final char ANNOTATION_MARK = '@';
  private static final String IS_SAME_KIND = "isSameKind";
  private static final String SAME_KIND_ATTRIBUTE = "sameKind";
  private static final String SAME_MATCH = "SAME";
  private static final String DIFFERENT_MATCH = "DIFFERENT";
  private static final Set<String> CONDITIONS =
      Set.of("isReference", "isFloatingPoint", "is", IS_SAME_KIND);
  private static final Pattern WORD = Pattern.compile("\\b[A-Za-z_][A-Za-z0-9_]*\\b");
  private static final Pattern IMPORT =
      Pattern.compile("(?m)^import\\s+(static\\s+)?([\\w.]+?)(\\.\\*)?\\s*;[ \\t]*\\n?");

  // Java operator precedence levels; a higher level binds tighter.
  private static final int ATOM = 100;
  private static final int UNARY = 14;
  private static final int ADDITIVE = 12;
  private static final int RELATIONAL = 10;
  private static final int EQUALITY = 9;
  private static final int CONDITIONAL = 3;

  private record Expansion(String text, int precedence) {}

  private final Trees trees;
  private final SourcePositions positions;
  private final CompilationUnitTree unit;
  private final ClassTree template;
  private final String templateName;
  private final String templateQualifiedName;
  private final String source;
  private final SourceEdits edits;
  private final StyleConfig style;
  private final Kind key;
  private final Kind value;
  private final Map<String, String> nameOverrides;
  private final Map<String, List<String>> nestedGenerics = new HashMap<>();
  private final Set<String> requiredImports = new TreeSet<>();
  private boolean hasErrors;

  Specializer(
      Trees trees,
      CompilationUnitTree unit,
      ClassTree template,
      String templateQualifiedName,
      String source,
      StyleConfig style,
      Kind key,
      Kind value,
      Map<String, String> nameOverrides) {
    this.trees = trees;
    this.positions = trees.getSourcePositions();
    this.unit = unit;
    this.template = template;
    this.templateName = template.getSimpleName().toString();
    this.templateQualifiedName = templateQualifiedName;
    this.source = source;
    this.edits = new SourceEdits(source);
    this.style = style;
    this.key = key;
    this.value = value;
    this.nameOverrides = nameOverrides;
  }

  /** The simple name of the generated type, or {@code null} if the template name is invalid. */
  String generatedName() {
    return generatedNameFor(templateName);
  }

  boolean failed() {
    return hasErrors;
  }

  /** Produces the specialized compilation unit. */
  String generate() {
    collectNestedGenerics(template);
    scan(new TreePath(unit), null);
    return finish(edits.renderAll());
  }

  // ---------------------------------------------------------------------------------------------
  // Tree visitors

  @Override
  public Void scan(Tree tree, Void p) {
    if (tree == null || isImplicit(tree)) {
      return null;
    }
    return super.scan(tree, null);
  }

  @Override
  public Void visitImport(ImportTree node, Void p) {
    String name = node.getQualifiedIdentifier().toString();
    String simple = name.substring(name.lastIndexOf('.') + 1);
    if (name.startsWith(CODEGEN_PACKAGE) || style.annotationNames().contains(simple)) {
      deleteLines(start(node), end(node));
      return null;
    }
    return super.visitImport(node, null);
  }

  @Override
  public Void visitClass(ClassTree node, Void p) {
    if (!isKept(node.getModifiers())) {
      deleteMember(node);
      return null;
    }
    if (node == template) {
      rewriteTopLevelHeader(node);
    } else {
      scan(node.getModifiers(), null);
    }
    rewriteTypeParameters(node.getTypeParameters());
    scan(node.getExtendsClause(), null);
    for (Tree tree : node.getImplementsClause()) {
      scan(tree, null);
    }
    for (Tree member : node.getMembers()) {
      scan(member, null);
    }
    return null;
  }

  @Override
  public Void visitMethod(MethodTree node, Void p) {
    if (!isKept(node.getModifiers())) {
      deleteMember(node);
      return null;
    }
    scan(node.getModifiers(), null);
    rewriteTypeParameters(node.getTypeParameters());
    if (node.getName().contentEquals("<init>") && enclosingTree() == template) {
      renameConstructor(node);
    }
    scan(node.getReturnType(), null);
    scan(node.getReceiverParameter(), null);
    for (Tree parameter : node.getParameters()) {
      scan(parameter, null);
    }
    for (Tree thrown : node.getThrows()) {
      scan(thrown, null);
    }
    scan(node.getBody(), null);
    scan(node.getDefaultValue(), null);
    return null;
  }

  @Override
  public Void visitVariable(VariableTree node, Void p) {
    if (enclosingTree() instanceof ClassTree && !isKept(node.getModifiers())) {
      deleteMember(node);
      return null;
    }
    return super.visitVariable(node, null);
  }

  @Override
  public Void visitAnnotation(AnnotationTree node, Void p) {
    if (isCodegenAnnotation(node)) {
      deleteLines(start(node), end(node));
      return null;
    }
    return super.visitAnnotation(node, null);
  }

  @Override
  public Void visitIdentifier(IdentifierTree node, Void p) {
    String name = node.getName().toString();
    if (isTypeVariable(name)) {
      String replacement = typeVariableReplacement(node, kindOf(name));
      if (replacement != null) {
        edits.replace(start(node), end(node), replacement);
      }
      return null;
    }
    String generated = generatedNameFor(name);
    if (generated != null) {
      edits.replace(start(node), end(node), generated);
    }
    return null;
  }

  @Override
  public Void visitMemberSelect(MemberSelectTree node, Void p) {
    super.visitMemberSelect(node, null);
    String name = node.getIdentifier().toString();
    String generated = generatedNameFor(name);
    if (generated != null) {
      int end = end(node);
      edits.replace(end - name.length(), end, generated);
    }
    return null;
  }

  @Override
  public Void visitParameterizedType(ParameterizedTypeTree node, Void p) {
    super.visitParameterizedType(node, null);
    Tree base = node.getType();
    String baseName = simpleName(base);
    boolean templateReference = generatedNameFor(baseName) != null;
    List<String> nestedParameters = nestedGenerics.get(baseName);
    if (!templateReference && nestedParameters == null) {
      return null;
    }

    List<String> arguments = new ArrayList<>();
    for (Tree argument : node.getTypeArguments()) {
      if (argument instanceof IdentifierTree identifier
          && isTypeVariable(identifier.getName().toString())) {
        Kind kind = kindOf(identifier.getName().toString());
        if (kind == Kind.OBJECT && (templateReference || style.genericReference())) {
          arguments.add(style.referenceType());
        }
      } else {
        arguments.add(render(argument));
      }
    }

    boolean diamond = node.getTypeArguments().isEmpty();
    boolean keepDiamond =
        templateReference
            ? key == Kind.OBJECT || value == Kind.OBJECT
            : style.genericReference()
                && nestedParameters.stream()
                    .anyMatch(name -> isTypeVariable(name) && kindOf(name) == Kind.OBJECT);
    String text = render(base);
    if (!arguments.isEmpty()) {
      text += "<" + String.join(", ", arguments) + ">";
    } else if (diamond && keepDiamond) {
      text += "<>";
    }
    edits.replace(start(node), end(node), text);
    return null;
  }

  @Override
  public Void visitMethodInvocation(MethodInvocationTree node, Void p) {
    String intrinsic = intrinsicName(node);
    if (intrinsic == null) {
      return super.visitMethodInvocation(node, null);
    }
    for (Tree argument : node.getArguments()) {
      scan(argument, null);
    }
    Kind kind = witness(node);
    if (kind == null) {
      return null;
    }
    Expansion expansion = expand(intrinsic, kind, node);
    if (expansion == null) {
      return null;
    }
    String text = expansion.text();
    if (needsParentheses(expansion.precedence())) {
      text = "(" + text + ")";
    }
    edits.replace(start(node), end(node), text);
    return null;
  }

  @Override
  public Void visitIf(IfTree node, Void p) {
    ExpressionTree condition = stripParentheses(node.getCondition());
    boolean negate = false;
    if (condition instanceof UnaryTree unary && unary.getKind() == Tree.Kind.LOGICAL_COMPLEMENT) {
      negate = true;
      condition = stripParentheses(unary.getExpression());
    }
    if (!(condition instanceof MethodInvocationTree invocation)) {
      return super.visitIf(node, null);
    }
    String intrinsic = intrinsicName(invocation);
    if (intrinsic == null || !CONDITIONS.contains(intrinsic)) {
      return super.visitIf(node, null);
    }
    boolean result;
    if (IS_SAME_KIND.equals(intrinsic)) {
      result = key == value;
    } else {
      Kind kind = witness(invocation);
      if (kind == null) {
        return null;
      }
      result =
          switch (intrinsic) {
            case "isReference" -> kind == Kind.OBJECT;
            case "isFloatingPoint" -> KindSyntax.of(kind).isFloatingPoint();
            default -> kindsOf(invocation.getArguments()).contains(kind);
          };
    }
    StatementTree chosen = result != negate ? node.getThenStatement() : node.getElseStatement();
    if (chosen == null) {
      deleteLines(start(node), end(node));
      return null;
    }

    scan(chosen, null);
    if (chosen instanceof BlockTree block) {
      List<? extends StatementTree> statements = block.getStatements();
      if (statements.isEmpty()) {
        deleteLines(start(node), end(node));
        return null;
      }
      int first = start(statements.get(0));
      String text = render(first, end(statements.get(statements.size() - 1)));
      int delta = column(first) - column(start(node));
      edits.replace(start(node), end(node), dedent(text, delta));
    } else {
      edits.replace(start(node), end(node), render(chosen));
    }
    return null;
  }

  @Override
  public Void visitLiteral(LiteralTree node, Void p) {
    if (node.getKind() == Tree.Kind.STRING_LITERAL) {
      String text = source.substring(start(node), end(node));
      String renamed = renameWords(text);
      if (!renamed.equals(text)) {
        edits.replace(start(node), end(node), renamed);
      }
    }
    return null;
  }

  // ---------------------------------------------------------------------------------------------
  // Declarations

  private void rewriteTopLevelHeader(ClassTree node) {
    ModifiersTree modifiers = node.getModifiers();
    List<String> annotations = new ArrayList<>();
    annotations.add(
        "@Generated(\n    value = \""
            + PROCESSOR_NAME
            + "\",\n    comments = \"from "
            + templateQualifiedName
            + "\")");
    for (AnnotationTree annotation : modifiers.getAnnotations()) {
      if (!isCodegenAnnotation(annotation)) {
        scan(annotation, null);
        annotations.add(render(annotation));
      }
    }

    Set<Modifier> flags = EnumSet.noneOf(Modifier.class);
    flags.addAll(modifiers.getFlags());
    switch (style.visibility()) {
      case PUBLIC -> {
        flags.removeAll(EnumSet.of(Modifier.PROTECTED, Modifier.PRIVATE));
        flags.add(Modifier.PUBLIC);
      }
      case PACKAGE -> flags.removeAll(EnumSet.of(Modifier.PUBLIC, Modifier.PROTECTED));
      case SAME -> {}
    }
    String flagText =
        flags.stream()
            .sorted(Comparator.naturalOrder())
            .map(Modifier::toString)
            .collect(Collectors.joining(" "));

    int modifiersStart = start(modifiers);
    Matcher declaration =
        Pattern.compile(
                "\\b(class|interface|enum|record)\\s+(" + Pattern.quote(templateName) + ")\\b")
            .matcher(source);
    if (modifiersStart < 0 || !declaration.find(modifiersStart)) {
      error(node, "cannot locate the declaration of " + templateName);
      return;
    }
    int keyword = declaration.start(1);
    if (source.charAt(keyword - 1) == ANNOTATION_MARK) {
      keyword--;
    }
    edits.replace(
        modifiersStart,
        keyword,
        String.join("\n", annotations) + "\n" + (flagText.isEmpty() ? "" : flagText + " "));
    edits.replace(declaration.start(2), declaration.end(2), generatedName());
  }

  private void renameConstructor(MethodTree node) {
    int from = start(node);
    Matcher matcher =
        Pattern.compile("\\b" + Pattern.quote(templateName) + "\\s*\\(").matcher(source);
    if (!matcher.find(from) || matcher.start() > end(node)) {
      error(node, "cannot locate constructor name");
      return;
    }
    edits.replace(matcher.start(), matcher.start() + templateName.length(), generatedName());
  }

  private void rewriteTypeParameters(List<? extends TypeParameterTree> parameters) {
    if (parameters.isEmpty()) {
      return;
    }
    boolean specialized =
        parameters.stream().anyMatch(parameter -> isTypeVariable(parameter.getName().toString()));
    if (!specialized) {
      for (TypeParameterTree parameter : parameters) {
        scan(parameter, null);
      }
      return;
    }

    List<String> kept = new ArrayList<>();
    for (TypeParameterTree parameter : parameters) {
      String name = parameter.getName().toString();
      if (isTypeVariable(name)) {
        if (kindOf(name) == Kind.OBJECT && style.genericReference()) {
          kept.add(style.referenceType());
        }
      } else {
        scan(parameter, null);
        kept.add(render(parameter));
      }
    }

    int open = source.lastIndexOf('<', start(parameters.get(0)));
    int close = source.indexOf('>', end(parameters.get(parameters.size() - 1)));
    int end = close + 1;
    if (kept.isEmpty()
        && open > 0
        && source.charAt(open - 1) == ' '
        && end < source.length()
        && source.charAt(end) == ' ') {
      end++;
    }
    edits.replace(open, end, kept.isEmpty() ? "" : "<" + String.join(", ", kept) + ">");
  }

  private void collectNestedGenerics(ClassTree root) {
    new TreePathScanner<Void, Void>() {
      @Override
      public Void visitClass(ClassTree node, Void p) {
        if (node != root
            && node.getTypeParameters().stream()
                .anyMatch(parameter -> isTypeVariable(parameter.getName().toString()))) {
          nestedGenerics.put(
              node.getSimpleName().toString(),
              node.getTypeParameters().stream()
                  .map(parameter -> parameter.getName().toString())
                  .toList());
        }
        return super.visitClass(node, null);
      }
    }.scan(new TreePath(new TreePath(unit), root), null);
  }

  private boolean isKept(ModifiersTree modifiers) {
    for (AnnotationTree annotation : modifiers.getAnnotations()) {
      String type = annotation.getAnnotationType().toString();
      if (!type.endsWith("Primitive.Only")) {
        continue;
      }
      for (ExpressionTree argument : annotation.getArguments()) {
        if (!(argument instanceof AssignmentTree assignment)) {
          error(argument, "@Primitive.Only arguments must be named");
          continue;
        }
        String attribute = assignment.getVariable().toString();
        ExpressionTree expression = assignment.getExpression();
        if (SAME_KIND_ATTRIBUTE.equals(attribute)) {
          String matchName = simpleName(expression);
          if (SAME_MATCH.equals(matchName) && key != value) {
            return false;
          }
          if (DIFFERENT_MATCH.equals(matchName) && key == value) {
            return false;
          }
          continue;
        }
        Set<Kind> kinds =
            kindsOf(
                expression instanceof NewArrayTree array
                    ? array.getInitializers()
                    : List.of(expression));
        Kind actual = "keys".equals(attribute) ? key : value;
        if (!kinds.isEmpty() && !kinds.contains(actual)) {
          return false;
        }
      }
    }
    return true;
  }

  private static Set<Kind> kindsOf(List<? extends ExpressionTree> expressions) {
    Set<Kind> kinds = EnumSet.noneOf(Kind.class);
    for (ExpressionTree expression : expressions) {
      String text = expression.toString();
      kinds.add(Kind.valueOf(text.substring(text.lastIndexOf('.') + 1)));
    }
    return kinds;
  }

  private boolean isCodegenAnnotation(AnnotationTree annotation) {
    String type = annotation.getAnnotationType().toString();
    String simple = type.substring(type.lastIndexOf('.') + 1);
    return CODEGEN_ANNOTATION.matcher(type).matches() || style.annotationNames().contains(simple);
  }

  // ---------------------------------------------------------------------------------------------
  // Types

  private String typeVariableReplacement(IdentifierTree node, Kind kind) {
    Tree parent = parentTree();
    if (parent instanceof ParameterizedTypeTree parameterized
        && parameterized.getTypeArguments().contains(node)) {
      String baseName = simpleName(parameterized.getType());
      if (generatedNameFor(baseName) != null || nestedGenerics.containsKey(baseName)) {
        return null;
      }
      return kind == Kind.OBJECT ? style.referenceType() : KindSyntax.of(kind).boxed;
    }
    if (parent instanceof MethodInvocationTree invocation
        && invocation.getTypeArguments().contains(node)) {
      return kind == Kind.OBJECT ? style.referenceType() : KindSyntax.of(kind).boxed;
    }
    if (parent instanceof WildcardTree) {
      return kind == Kind.OBJECT ? style.referenceType() : KindSyntax.of(kind).boxed;
    }
    if (parent instanceof ArrayTypeTree) {
      return kind == Kind.OBJECT ? "Object" : KindSyntax.of(kind).keyword;
    }
    return kind == Kind.OBJECT ? style.referenceType() : KindSyntax.of(kind).keyword;
  }

  private String generatedNameFor(String simpleName) {
    String override = nameOverrides.get(simpleName);
    if (override != null) {
      return override
          .replace("{K}", KindSyntax.of(key).fragment)
          .replace("{V}", KindSyntax.of(value).fragment);
    }
    return style.generatedName(simpleName, key, value);
  }

  private static boolean isTypeVariable(String name) {
    return KEY_VARIABLE.equals(name) || VALUE_VARIABLE.equals(name);
  }

  private Kind kindOf(String typeVariable) {
    return KEY_VARIABLE.equals(typeVariable) ? key : value;
  }

  private static String simpleName(Tree tree) {
    if (tree instanceof IdentifierTree identifier) {
      return identifier.getName().toString();
    }
    if (tree instanceof MemberSelectTree select) {
      return select.getIdentifier().toString();
    }
    return "";
  }

  // ---------------------------------------------------------------------------------------------
  // Intrinsics

  private static String intrinsicName(MethodInvocationTree node) {
    if (!(node.getMethodSelect() instanceof MemberSelectTree select)) {
      return null;
    }
    String qualifier = select.getExpression().toString();
    if (!"Primitive".equals(qualifier) && !(CODEGEN_PACKAGE + "Primitive").equals(qualifier)) {
      return null;
    }
    return select.getIdentifier().toString();
  }

  private Kind witness(MethodInvocationTree node) {
    if (node.getTypeArguments().size() == 1
        && node.getTypeArguments().get(0) instanceof IdentifierTree identifier
        && isTypeVariable(identifier.getName().toString())) {
      return kindOf(identifier.getName().toString());
    }
    error(node, "intrinsics need a K or V type witness, e.g. Primitive.<V>empty()");
    return null;
  }

  private Expansion expand(String name, Kind kind, MethodInvocationTree node) {
    List<? extends ExpressionTree> args = node.getArguments();
    String keyword = KindSyntax.of(kind).keyword;
    return switch (name) {
      case "empty" ->
          new Expansion(
              KindSyntax.of(kind).zero, kind == Kind.BYTE || kind == Kind.SHORT ? UNARY : ATOM);
      case "newArray" ->
          new Expansion(
              "new " + (kind == Kind.OBJECT ? "Object" : keyword) + "[" + render(args.get(0)) + "]",
              ATOM);
      case "cast" ->
          kind == Kind.OBJECT
              ? new Expansion(
                  "(" + style.referenceType() + ") " + operand(args.get(0), UNARY), UNARY)
              : passThrough(args.get(0));
      case "equals" -> expandEquals(kind, args.get(0), args.get(1));
      case "hashBits" -> expandHashBits(kind, args.get(0));
      case "min", "max" -> {
        if (!KindSyntax.of(kind).isNumeric()) {
          yield unsupported(node, name, kind);
        }
        yield new Expansion(
            KindSyntax.of(kind).boxed + ("min".equals(name) ? ".MIN_VALUE" : ".MAX_VALUE"), ATOM);
      }
      case "add" -> {
        if (!KindSyntax.of(kind).isNumeric()) {
          yield unsupported(node, name, kind);
        }
        yield new Expansion(
            operand(args.get(0), ADDITIVE) + " + " + operand(args.get(1), ADDITIVE + 1), ADDITIVE);
      }
      case "increment", "decrement" -> {
        if (!KindSyntax.of(kind).isIntegral()) {
          yield unsupported(node, name, kind);
        }
        String core =
            operand(args.get(0), ADDITIVE)
                + ("increment".equals(name) ? " + " : " - ")
                + (kind == Kind.LONG ? "1L" : "1");
        yield KindSyntax.of(kind).isSubInt()
            ? new Expansion("(" + keyword + ") (" + core + ")", UNARY)
            : new Expansion(core, ADDITIVE);
      }
      case "lt", "le", "gt", "ge" -> {
        if (!KindSyntax.of(kind).isNumeric()) {
          yield unsupported(node, name, kind);
        }
        String operator =
            switch (name) {
              case "lt" -> " < ";
              case "le" -> " <= ";
              case "gt" -> " > ";
              default -> " >= ";
            };
        yield new Expansion(
            operand(args.get(0), RELATIONAL) + operator + operand(args.get(1), RELATIONAL),
            RELATIONAL);
      }
      case "value" -> expandValue(kind, args.get(0));
      case "cardinality" -> new Expansion(KindSyntax.of(kind).cardinality, ATOM);
      case "isReference", "isFloatingPoint", "is" -> {
        error(node, "Primitive." + name + "() is only allowed as an if condition");
        yield null;
      }
      default -> {
        error(node, "unknown intrinsic Primitive." + name);
        yield null;
      }
    };
  }

  private Expansion expandEquals(Kind kind, ExpressionTree left, ExpressionTree right) {
    return switch (kind) {
      case FLOAT ->
          new Expansion(
              "Float.floatToIntBits("
                  + render(left)
                  + ") == Float.floatToIntBits("
                  + render(right)
                  + ")",
              EQUALITY);
      case DOUBLE ->
          new Expansion(
              "Double.doubleToLongBits("
                  + render(left)
                  + ") == Double.doubleToLongBits("
                  + render(right)
                  + ")",
              EQUALITY);
      case OBJECT -> {
        requiredImports.add("java.util.Objects");
        yield new Expansion("Objects.equals(" + render(left) + ", " + render(right) + ")", ATOM);
      }
      default ->
          new Expansion(operand(left, EQUALITY) + " == " + operand(right, EQUALITY), EQUALITY);
    };
  }

  private Expansion expandHashBits(Kind kind, ExpressionTree argument) {
    return switch (kind) {
      case FLOAT -> new Expansion("Float.floatToIntBits(" + render(argument) + ")", ATOM);
      case DOUBLE -> new Expansion("Double.doubleToLongBits(" + render(argument) + ")", ATOM);
      case BOOLEAN -> new Expansion("(" + operand(argument, CONDITIONAL) + " ? 1L : 0L)", ATOM);
      case OBJECT -> {
        requiredImports.add("java.util.Objects");
        yield new Expansion("Objects.hashCode(" + render(argument) + ")", ATOM);
      }
      default -> passThrough(argument);
    };
  }

  private Expansion expandValue(Kind kind, ExpressionTree seed) {
    Long literal = longLiteral(seed);
    if (literal != null) {
      long n = literal;
      int sign = n < 0 ? UNARY : ATOM;
      return switch (kind) {
        case BYTE, SHORT, CHAR ->
            new Expansion("(" + KindSyntax.of(kind).keyword + ") " + n, UNARY);
        case INT ->
            n == (int) n
                ? new Expansion(Long.toString(n), sign)
                : new Expansion("(int) " + n + "L", UNARY);
        case LONG -> new Expansion(n + "L", sign);
        case FLOAT -> new Expansion(n + ".0f", sign);
        case DOUBLE -> new Expansion(n + ".0d", sign);
        case BOOLEAN -> new Expansion((n & 1L) == 1L ? "true" : "false", ATOM);
        case OBJECT -> new Expansion("\"v" + n + "\"", ATOM);
      };
    }
    return switch (kind) {
      // The intrinsic's parameter is already a long, so the seed is used as is.
      case LONG -> passThrough(seed);
      case BOOLEAN -> new Expansion("(" + operand(seed, 8) + " & 1) == 1", EQUALITY);
      case OBJECT -> new Expansion("\"v\" + " + operand(seed, ADDITIVE), ADDITIVE);
      default ->
          new Expansion("(" + KindSyntax.of(kind).keyword + ") " + operand(seed, UNARY), UNARY);
    };
  }

  private Expansion unsupported(Tree node, String name, Kind kind) {
    error(node, "Primitive." + name + "() is not supported for " + kind);
    return null;
  }

  private Expansion passThrough(ExpressionTree argument) {
    return new Expansion(render(argument), precedenceOf(argument));
  }

  /** Renders {@code tree}, parenthesized unless it binds tighter than {@code level}. */
  private String operand(ExpressionTree tree, int level) {
    String text = render(tree);
    return precedenceOf(tree) <= level ? "(" + text + ")" : text;
  }

  private static int precedenceOf(Tree tree) {
    if (tree instanceof LiteralTree) {
      return ATOM;
    }
    return switch (tree.getKind()) {
      case IDENTIFIER,
          MEMBER_SELECT,
          METHOD_INVOCATION,
          ARRAY_ACCESS,
          PARENTHESIZED,
          NEW_CLASS,
          NEW_ARRAY,
          POSTFIX_INCREMENT,
          POSTFIX_DECREMENT ->
          ATOM;
      case TYPE_CAST,
          UNARY_PLUS,
          UNARY_MINUS,
          PREFIX_INCREMENT,
          PREFIX_DECREMENT,
          BITWISE_COMPLEMENT,
          LOGICAL_COMPLEMENT ->
          UNARY;
      case MULTIPLY, DIVIDE, REMAINDER -> 13;
      case PLUS, MINUS -> ADDITIVE;
      case LEFT_SHIFT, RIGHT_SHIFT, UNSIGNED_RIGHT_SHIFT -> 11;
      case LESS_THAN, LESS_THAN_EQUAL, GREATER_THAN, GREATER_THAN_EQUAL, INSTANCE_OF -> RELATIONAL;
      case EQUAL_TO, NOT_EQUAL_TO -> EQUALITY;
      case AND -> 8;
      case XOR -> 7;
      case OR -> 6;
      case CONDITIONAL_AND -> 5;
      case CONDITIONAL_OR -> 4;
      case CONDITIONAL_EXPRESSION -> CONDITIONAL;
      case LAMBDA_EXPRESSION, MEMBER_REFERENCE, SWITCH_EXPRESSION -> 1;
      default -> 2;
    };
  }

  private boolean needsParentheses(int precedence) {
    if (precedence >= ATOM) {
      return false;
    }
    Tree node = getCurrentPath().getLeaf();
    Tree parent = parentTree();
    if (parent instanceof MemberSelectTree
        || parent instanceof MemberReferenceTree
        || (parent instanceof ArrayAccessTree access && access.getExpression() == node)) {
      return true;
    }
    if (parent instanceof BinaryTree binary) {
      int level = precedenceOf(binary);
      return binary.getRightOperand() == node ? precedence <= level : precedence < level;
    }
    if (parent instanceof UnaryTree) {
      return precedence <= UNARY;
    }
    if (parent instanceof TypeCastTree) {
      return precedence < UNARY;
    }
    if (parent instanceof InstanceOfTree) {
      return precedence <= RELATIONAL;
    }
    if (parent instanceof ConditionalExpressionTree) {
      return precedence <= CONDITIONAL;
    }
    return false;
  }

  private static Long longLiteral(ExpressionTree tree) {
    if (tree instanceof LiteralTree literal && literal.getValue() instanceof Number number) {
      return number instanceof Integer || number instanceof Long ? number.longValue() : null;
    }
    if (tree instanceof UnaryTree unary && unary.getKind() == Tree.Kind.UNARY_MINUS) {
      Long inner = longLiteral(unary.getExpression());
      return inner == null ? null : -inner;
    }
    return null;
  }

  private static ExpressionTree stripParentheses(ExpressionTree tree) {
    ExpressionTree result = tree;
    while (result instanceof ParenthesizedTree parenthesized) {
      result = parenthesized.getExpression();
    }
    return result;
  }

  // ---------------------------------------------------------------------------------------------
  // Text helpers

  private int start(Tree tree) {
    return (int) positions.getStartPosition(unit, tree);
  }

  private int end(Tree tree) {
    return (int) positions.getEndPosition(unit, tree);
  }

  private boolean isImplicit(Tree tree) {
    return positions.getStartPosition(unit, tree) == Diagnostic.NOPOS
        || positions.getEndPosition(unit, tree) == Diagnostic.NOPOS;
  }

  private String render(Tree tree) {
    return render(start(tree), end(tree));
  }

  private String render(int start, int end) {
    return edits.render(start, end);
  }

  private Tree parentTree() {
    TreePath parent = getCurrentPath().getParentPath();
    return parent == null ? null : parent.getLeaf();
  }

  private Tree enclosingTree() {
    return parentTree();
  }

  private int column(int position) {
    return position - (source.lastIndexOf('\n', position - 1) + 1);
  }

  private static String dedent(String text, int delta) {
    if (delta <= 0) {
      return text;
    }
    String prefix = " ".repeat(delta);
    String[] lines = text.split("\n", -1);
    StringBuilder result = new StringBuilder(lines[0]);
    for (int i = 1; i < lines.length; i++) {
      String line = lines[i];
      result.append('\n').append(line.startsWith(prefix) ? line.substring(delta) : line);
    }
    return result.toString();
  }

  /** Deletes a member together with its doc comment and the lines it occupies. */
  private void deleteMember(Tree member) {
    int start = start(member);
    int cursor = start - 1;
    while (cursor >= 0 && Character.isWhitespace(source.charAt(cursor))) {
      cursor--;
    }
    if (cursor > 0 && source.startsWith("*/", cursor - 1)) {
      int docStart = source.lastIndexOf("/**", cursor);
      if (docStart >= 0) {
        start = docStart;
      }
    }
    deleteLines(start, end(member));
  }

  /** Deletes {@code [start, end)}, widening to whole lines when nothing else is on them. */
  private void deleteLines(int start, int end) {
    int lineStart = start;
    while (lineStart > 0
        && (source.charAt(lineStart - 1) == ' ' || source.charAt(lineStart - 1) == '\t')) {
      lineStart--;
    }
    int lineEnd = end;
    while (lineEnd < source.length()
        && (source.charAt(lineEnd) == ' ' || source.charAt(lineEnd) == '\t')) {
      lineEnd++;
    }
    boolean ownsLine =
        (lineStart == 0 || source.charAt(lineStart - 1) == '\n')
            && (lineEnd == source.length() || source.charAt(lineEnd) == '\n');
    if (ownsLine) {
      lineEnd = Math.min(source.length(), lineEnd + 1);
      boolean blankBefore =
          lineStart >= 2
              && source.charAt(lineStart - 1) == '\n'
              && source.charAt(lineStart - 2) == '\n';
      if (blankBefore && lineEnd < source.length() && source.charAt(lineEnd) == '\n') {
        lineEnd++;
      }
      edits.delete(lineStart, lineEnd);
    } else {
      int trailing = end;
      if (trailing < source.length() && source.charAt(trailing) == ' ') {
        trailing++;
      }
      edits.delete(start, trailing);
    }
  }

  private void error(Tree tree, String message) {
    hasErrors = true;
    trees.printMessage(Diagnostic.Kind.ERROR, message, tree, unit);
  }

  // ---------------------------------------------------------------------------------------------
  // Post-processing

  private String finish(String text) {
    String result = rewriteComments(text);
    result = fixImports(result);
    return result.replaceAll("\n{3,}", "\n\n");
  }

  private String renameWords(String text) {
    Matcher matcher = WORD.matcher(text);
    StringBuilder result = new StringBuilder();
    while (matcher.find()) {
      String generated = generatedNameFor(matcher.group());
      matcher.appendReplacement(
          result, Matcher.quoteReplacement(generated == null ? matcher.group() : generated));
    }
    matcher.appendTail(result);
    return result.toString();
  }

  private String rewriteComment(String comment) {
    return renameWords(
        comment
            .replace("{k}", KindSyntax.of(key).docWord())
            .replace("{v}", KindSyntax.of(value).docWord())
            .replace("{K}", KindSyntax.of(key).fragment)
            .replace("{V}", KindSyntax.of(value).fragment));
  }

  private String rewriteComments(String text) {
    StringBuilder result = new StringBuilder(text.length());
    int i = 0;
    int length = text.length();
    while (i < length) {
      char c = text.charAt(i);
      if (text.startsWith("\"\"\"", i)) {
        int close = text.indexOf("\"\"\"", i + 3);
        int end = close < 0 ? length : close + 3;
        result.append(text, i, end);
        i = end;
      } else if (c == '"' || c == '\'') {
        int end = i + 1;
        while (end < length && text.charAt(end) != c) {
          end += text.charAt(end) == '\\' ? 2 : 1;
        }
        end = Math.min(length, end + 1);
        result.append(text, i, end);
        i = end;
      } else if (text.startsWith("//", i)) {
        int newline = text.indexOf('\n', i);
        int end = newline < 0 ? length : newline;
        result.append(rewriteComment(text.substring(i, end)));
        i = end;
      } else if (text.startsWith("/*", i)) {
        int close = text.indexOf("*/", i + 2);
        int end = close < 0 ? length : close + 2;
        result.append(rewriteComment(text.substring(i, end)));
        i = end;
      } else {
        result.append(c);
        i++;
      }
    }
    return result.toString();
  }

  private String fixImports(String text) {
    Matcher matcher = IMPORT.matcher(text);
    List<String> statics = new ArrayList<>();
    List<String> regular = new ArrayList<>();
    int blockStart = -1;
    int blockEnd = -1;
    while (matcher.find()) {
      if (blockStart < 0) {
        blockStart = matcher.start();
      }
      blockEnd = matcher.end();
      String name = matcher.group(2) + (matcher.group(3) == null ? "" : ".*");
      (matcher.group(1) == null ? regular : statics).add(name);
    }

    regular.add("javax.annotation.processing.Generated");
    regular.addAll(requiredImports);

    String body;
    String head;
    String tail;
    if (blockStart < 0) {
      int packageEnd = text.indexOf(";", text.indexOf("package ")) + 1;
      head = text.substring(0, packageEnd) + "\n\n";
      tail = text.substring(packageEnd).replaceFirst("^\\s*", "");
    } else {
      head = text.substring(0, blockStart);
      tail = text.substring(blockEnd).replaceFirst("^\\s*", "");
    }
    body = tail;

    List<String> keptStatics =
        statics.stream().distinct().filter(i -> isUsed(i, body)).sorted().toList();
    List<String> keptRegular =
        regular.stream().distinct().filter(i -> isUsed(i, body)).sorted().toList();

    StringBuilder imports = new StringBuilder();
    keptStatics.forEach(i -> imports.append("import static ").append(i).append(";\n"));
    if (!keptStatics.isEmpty() && !keptRegular.isEmpty()) {
      imports.append('\n');
    }
    keptRegular.forEach(i -> imports.append("import ").append(i).append(";\n"));
    return head + imports + (imports.length() == 0 ? "" : "\n") + tail;
  }

  private static boolean isUsed(String qualifiedName, String body) {
    if (qualifiedName.endsWith(".*")) {
      return true;
    }
    String simple = qualifiedName.substring(qualifiedName.lastIndexOf('.') + 1);
    return Pattern.compile("\\b" + Pattern.quote(simple) + "\\b").matcher(body).find();
  }
}
