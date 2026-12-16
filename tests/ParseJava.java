import java.io.File;
import java.util.Arrays;
import javax.tools.*;
import com.sun.source.util.JavacTask;

class ParseJava {
    public static void main(String[] args) throws Exception {
        JavaCompiler c = ToolProvider.getSystemJavaCompiler();
        if (c == null) throw new IllegalStateException("JDK compiler not available");
        DiagnosticCollector<JavaFileObject> d = new DiagnosticCollector<>();
        try (StandardJavaFileManager f = c.getStandardFileManager(d,null,null)) {
            JavacTask t = (JavacTask)c.getTask(null,f,d,Arrays.asList("-proc:none"),null,f.getJavaFileObjectsFromStrings(Arrays.asList(args)));
            t.parse();
            for (Diagnostic<?> x:d.getDiagnostics()) {
                System.out.println(x);
                if(x.getKind()==Diagnostic.Kind.ERROR) throw new AssertionError("Syntax error");
            }
        }
        System.out.println("PASS: parsed "+args.length+" Java source files (syntax only)");
    }
}
