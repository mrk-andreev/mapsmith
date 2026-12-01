package name.mrkandreev.mapsmith.codegen.processor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Position-based replacements over an immutable source text.
 *
 * <p>Edits are added bottom-up: an edit that encloses earlier edits absorbs them, so a parent node
 * can {@link #render render} its children (with their edits applied) and then replace itself.
 */
final class SourceEdits {
  private record Edit(int start, int end, String text) {}

  private final String source;
  private final TreeMap<Integer, Edit> edits = new TreeMap<>();

  SourceEdits(String source) {
    this.source = source;
  }

  /** Replaces {@code [start, end)}; enclosed edits are discarded. */
  void replace(int start, int end, String text) {
    if (start < 0 || end < start || end > source.length()) {
      throw new IllegalArgumentException("invalid range " + start + ".." + end);
    }
    Map.Entry<Integer, Edit> before = edits.lowerEntry(start);
    if (before != null && before.getValue().end() > start) {
      throw overlap(start, end, before.getValue());
    }
    List<Integer> enclosed = new ArrayList<>();
    for (Edit edit : edits.subMap(start, true, end, false).values()) {
      if (edit.end() > end) {
        throw overlap(start, end, edit);
      }
      enclosed.add(edit.start());
    }
    enclosed.forEach(edits::remove);
    edits.put(start, new Edit(start, end, text));
  }

  private IllegalStateException overlap(int start, int end, Edit existing) {
    return new IllegalStateException(
        "edit of '"
            + source.substring(start, end)
            + "' overlaps earlier edit of '"
            + source.substring(existing.start(), existing.end())
            + "'");
  }

  /** Deletes {@code [start, end)}. */
  void delete(int start, int end) {
    replace(start, end, "");
  }

  /** Renders {@code [start, end)} with all enclosed edits applied. */
  String render(int start, int end) {
    StringBuilder result = new StringBuilder();
    int position = start;
    for (Edit edit : edits.subMap(start, true, end, false).values()) {
      if (edit.end() > end) {
        throw new IllegalStateException("edit crosses render boundary at " + edit.start());
      }
      result.append(source, position, edit.start()).append(edit.text());
      position = edit.end();
    }
    return result.append(source, position, end).toString();
  }

  String renderAll() {
    return render(0, source.length());
  }
}
