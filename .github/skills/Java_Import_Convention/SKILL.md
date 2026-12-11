Java Import Convention

Always use explicit imports at the beginning of each Java source file.

Do not use fully qualified class names in variable declarations, method parameters, return types, annotations, or generic types when an import can be used.

Prefer import java.util.List; followed by List<Producto> instead of java.util.List<Producto>.

Apply the same convention to Java standard library classes, Jakarta Persistence, Spring, Lombok, and other dependencies.

Organize imports and remove unused imports.

Do not use wildcard imports (import java.util.*;).

Fully qualified names are allowed only when necessary to resolve an actual naming conflict or when explicitly required by the framework.