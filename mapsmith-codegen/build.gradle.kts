plugins { `java-library` }

description = "Annotation processor that stamps out mapsmith primitive specializations."

dependencies { implementation(project(":mapsmith-codegen-annotations")) }
