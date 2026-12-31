import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.regex.Pattern;

import org.jetbrains.kotlin.cli.CompilerConfigurationCreationKt;
import org.jetbrains.kotlin.cli.jvm.compiler.EnvironmentConfigFiles;
import org.jetbrains.kotlin.cli.jvm.compiler.KotlinCoreEnvironment;
import org.jetbrains.kotlin.com.intellij.openapi.util.Disposer;
import org.jetbrains.kotlin.com.intellij.psi.PsiElement;
import org.jetbrains.kotlin.com.intellij.psi.PsiWhiteSpace;
import org.jetbrains.kotlin.com.intellij.psi.PsiComment;
import org.jetbrains.kotlin.config.CompilerConfiguration;
import org.jetbrains.kotlin.psi.*;

/** Syntax-only check. Parse user Kotlin without executing it or resolving application code. */
public final class AuroraUiCheck {
    private static final String HEADER = "# Aurora UI exceptions v1\tpath\trule\tdeclaration and call fingerprint\toccurrence";
    private static final Set<String> IGNORED = Set.of(".git", ".gradle", ".kotlin", ".idea", "node_modules", "build", "out");
    private static final Set<String> PALETTE = Set.of("Red", "Green", "Blue", "Black", "White",
        "Gray", "LightGray", "DarkGray", "Yellow", "Cyan", "Magenta");
    private static final Set<String> RAW_TEXT = Set.of("BasicTextField", "BasicSecureTextField", "BasicText", "ClickableText");
    private static final Set<String> MATERIAL = Set.of(
        "Button", "TextButton", "OutlinedButton", "FilledTonalButton", "IconButton", "FloatingActionButton",
        "ElevatedButton", "Text", "Icon", "TextField", "OutlinedTextField", "MaterialTheme", "Surface", "Card",
        "Divider", "Scaffold", "AlertDialog", "DropdownMenu", "DropdownMenuItem", "Slider", "Switch", "Checkbox",
        "RadioButton", "TopAppBar", "NavigationBar", "Tab", "TabRow", "Snackbar", "CircularProgressIndicator",
        "LinearProgressIndicator", "AssistChip", "FilterChip", "ListItem", "SearchBar", "Typography", "Shapes"
    );
    private static final List<String> FOREIGN = List.of(
        "androidx.compose.material.", "androidx.compose.material3.", "org.jetbrains.compose.material.",
        "org.jetbrains.compose.material3.", "com.google.android.material.", "org.jetbrains.jewel.ui.component.",
        "android.widget.", "androidx.appcompat.widget.", "com.slack.circuit.overlay."
    );
    private static final Set<String> RAW_STYLE = Set.of(
        "androidx.compose.ui.graphics.Color", "androidx.compose.ui.text.TextStyle",
        "androidx.compose.ui.unit.Dp", "androidx.compose.ui.unit.TextUnit",
        "androidx.compose.foundation.shape.RoundedCornerShape", "androidx.compose.foundation.shape.CutCornerShape"
    );
    private static final Pattern NUMBER = Pattern.compile("[-+]?(?:[0-9][0-9_]*(?:\\.[0-9_]*)?|\\.[0-9]+)[fFdDlL]?");
    private static final Pattern PRODUCTION = Pattern.compile(
        "(?:^|/)src/(?:main|debug|release|[\\w-]+Main)/.+\\.kt$"
    );
    private static final Map<String, String> ADVICE = Map.of(
        "UI01", "Replace a foreign UI import or call with the corresponding Aurora component.",
        "UI02", "Use AuroraText or an Aurora field instead of a raw text control.",
        "UI03", "Use Aurora semantic colors, type roles, sizes and shapes instead of local styles.",
        "UI04", "Use Aurora.spacing, Aurora.typography and layout tokens instead of literal dp/sp.",
        "UI05", "Keep AuroraTheme indication and focus behaviour.",
        "UI06", "Use the Aurora motion module for transitions.",
        "UI07", "Application sources cannot opt into Aurora's internal API."
    );

    private final Path root;
    private final Set<String> baseline = new TreeSet<>();
    private final Set<String> found = new TreeSet<>();
    private final Map<String, Integer> ordinals = new HashMap<>();
    private int fileCount;
    private int errors;
    private final boolean capture;

    private AuroraUiCheck(Path root, boolean capture) {
        this.root = root;
        this.capture = capture;
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 2 || !Set.of("verify", "capture").contains(args[1])) {
            throw new IllegalArgumentException("Expected <project> verify|capture [source roots...]");
        }
        var sourceRoots = Arrays.copyOfRange(args, 2, args.length);
        new AuroraUiCheck(Path.of(args[0]).toRealPath(), "capture".equals(args[1])).run(sourceRoots);
    }

    private void run(String[] sourceRoots) throws IOException {
        var state = root.resolve(".aurora");
        var mode = Files.readString(state.resolve("mode")).trim();
        var exceptions = state.resolve("existing-ui.tsv");
        if ("full".equals(mode)) {
            if (capture || Files.exists(exceptions)) throw new IOException("Full migration cannot have UI exceptions");
        } else if ("coexist".equals(mode)) {
            if (capture && Files.exists(exceptions)) throw new IOException("Existing exceptions are immutable");
            if (!capture) {
                var lines = Files.readAllLines(exceptions);
                if (lines.isEmpty() || !HEADER.equals(lines.get(0))) throw new IOException("Invalid Aurora baseline");
                baseline.addAll(lines.subList(1, lines.size()));
            }
        } else throw new IOException("Unknown Aurora integration mode");

        var disposable = Disposer.newDisposable("Aurora UI syntax check");
        try {
            var configuration = new CompilerConfiguration();
            CompilerConfigurationCreationKt.registerExtensionStorage(configuration);
            var env = KotlinCoreEnvironment.createForProduction(disposable, configuration, EnvironmentConfigFiles.JVM_CONFIG_FILES);
            var factory = new KtPsiFactory(env.getProject(), false);
            var sources = new TreeSet<Path>();
            var collect = new SimpleFileVisitor<Path>() {
                @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    if (dir.equals(root.resolve("vendor/aurora_compose")) ||
                        (!dir.equals(root) && IGNORED.contains(dir.getFileName().toString()))) {
                        return FileVisitResult.SKIP_SUBTREE;
                    }
                    return FileVisitResult.CONTINUE;
                }
                @Override public FileVisitResult visitFile(Path path, BasicFileAttributes attrs) {
                    if (PRODUCTION.matcher(relative(path)).find()) sources.add(path);
                    return FileVisitResult.CONTINUE;
                }
            };
            if (sourceRoots.length == 0) {
                Files.walkFileTree(root, collect);
            } else {
                for (String item : sourceRoots) {
                    var base = root.resolve(item).normalize();
                    if (Files.isDirectory(base)) Files.walkFileTree(base, collect);
                }
            }
            for (var path : sources) {
                var text = Files.readString(path).replace("\r\n", "\n");
                var kt = factory.createFile(path.getFileName().toString(), text);
                kt.accept(new Scan(kt, text, relative(path)));
                fileCount++;
            }
        } finally {
            Disposer.dispose(disposable);
        }
        if (fileCount == 0) throw new IOException("No Kotlin production sources found. Check the project root.");
        if (capture) {
            Files.writeString(exceptions, HEADER + "\n" + String.join("", found.stream().map(it -> it + "\n").toList()),
                StandardOpenOption.CREATE_NEW);
        }
        System.out.printf("Aurora %s • %d files • %d matches • %d new violations%n", mode, fileCount, found.size(), errors);
        if (errors > 0) throw new IllegalStateException("Aurora UI check failed (" + errors + ")");
    }

    private String relative(Path path) {
        return root.relativize(path).toString().replace('\\', '/');
    }

    private static String fingerprint(String key) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }

    private static boolean foreign(String name) {
        return FOREIGN.stream().anyMatch(name::startsWith);
    }

    // Ignore trivia, while retaining text and the enclosing named declaration.
    // Fingerprint a call, never an entire file or a line number.
    private static void tokens(PsiElement element, StringBuilder result) {
        if (element instanceof PsiWhiteSpace || element instanceof PsiComment || element instanceof KtLambdaArgument) return;
        if (element.getFirstChild() == null) result.append(element.getText()).append('\0');
        for (var child = element.getFirstChild(); child != null; child = child.getNextSibling()) tokens(child, result);
    }

    private final class Scan extends KtTreeVisitorVoid {
        private final String path;
        private final String source;
        private final Map<String, String> names = new HashMap<>();
        private final Set<String> stars = new HashSet<>();

        Scan(KtFile file, String source, String path) {
            this.path = path;
            this.source = source;
            for (var item : file.getImportDirectives()) {
                if (item.getImportedFqName() == null) continue;
                String qualified = item.getImportedFqName().asString();
                if (item.isAllUnder()) stars.add(qualified);
                else if (item.getImportedName() != null) names.put(item.getImportedName().asString(), qualified);
                if (foreign(qualified + ".")) report(item, "UI01", qualified);
                else if (qualified.endsWith(".AuroraInternalApi")) report(item, "UI07", qualified);
                else if (qualified.startsWith("androidx.compose.foundation.text.") && RAW_TEXT.contains(shortName(qualified)))
                    report(item, "UI02", qualified);
            }
            // Resolve simple in-file constructor aliases. Type names are legal in a function
            // signature. It is the construction of a local style that violates the rule.
            for (var declaration : file.getDeclarations()) {
                if (declaration instanceof KtTypeAlias alias && alias.getName() != null &&
                    alias.getTypeReference() != null) {
                    String type = resolve(alias.getTypeReference().getText());
                    if (RAW_STYLE.contains(type) || foreign(type)) names.put(alias.getName(), type);
                }
            }
        }

        private String shortName(String path) {
            return path.substring(path.lastIndexOf('.') + 1);
        }

        private boolean transition(String fq) {
            String name = shortName(fq);
            return fq.startsWith("androidx.compose.animation.") &&
                (name.startsWith("animate") || Set.of("AnimatedContent", "AnimatedVisibility", "Crossfade",
                    "updateTransition", "rememberInfiniteTransition", "rememberTransition").contains(name));
        }

        private String resolve(String plain) {
            String imported = names.get(plain);
            if (imported != null) return imported;
            for (var star : stars) {
                String fqName = star + "." + plain;
                if (RAW_STYLE.contains(fqName) || transition(fqName) || (foreign(fqName) && MATERIAL.contains(plain)) ||
                    (star.equals("androidx.compose.foundation.text") && RAW_TEXT.contains(plain))) return fqName;
            }
            return plain;
        }

        private void report(PsiElement element, String rule, String symbol) {
            var identity = new StringBuilder(symbol).append('\0');
            for (var p = element.getParent(); p != null; p = p.getParent()) {
                if (p instanceof KtNamedDeclaration named && named.getName() != null) identity.append(named.getName()).append('/');
            }
            tokens(element, identity);
            String key = path + "\t" + rule + "\t" + fingerprint(identity.toString());
            String id = key + "\t" + ordinals.merge(key, 1, Integer::sum);
            found.add(id);
            if (capture || baseline.contains(id)) return;
            int start = element.getTextRange().getStartOffset();
            long line = 1L + source.substring(0, start).chars().filter(c -> c == '\n').count();
            int column = start - source.lastIndexOf('\n', start - 1);
            System.err.printf("%s:%d:%d [%s] %s — %s%n", path, line, column, rule, symbol, ADVICE.get(rule));
            errors++;
        }

        @Override public void visitImportDirective(KtImportDirective directive) {
            // Imports were recorded above. They are not call sites.
        }

        @Override public void visitCallExpression(KtCallExpression call) {
            var callee = call.getCalleeExpression();
            if (callee != null) {
                String name = callee.getText().replace("`", "");
                String fq = resolve(name);
                if (call.getParent() instanceof KtDotQualifiedExpression dot && dot.getSelectorExpression() == call) {
                    String receiver = dot.getReceiverExpression().getText().replaceAll("\\s+", "");
                    if (receiver.startsWith("androidx.") || receiver.startsWith("org.") ||
                        receiver.startsWith("com.") || receiver.startsWith("android.")) fq = receiver + "." + name;
                }
                // Inner application types such as Edit.Color are unrelated to an imported
                // Color constructor. Conversion of existing ARGB data is also not a style.
                boolean nestedType = call.getParent() instanceof KtDotQualifiedExpression q &&
                    q.getSelectorExpression() == call && Character.isUpperCase(q.getReceiverExpression().getText().charAt(0));
                boolean importedColor = fq.equals("androidx.compose.ui.graphics.Color") &&
                    call.getValueArguments().size() == 1 &&
                    call.getValueArguments().get(0).getText().matches("(?:[A-Za-z_][A-Za-z0-9_]*\\.)?toArgb\\(\\)");
                if (foreign(fq)) report(call, "UI01", fq);
                else if (fq.startsWith("androidx.compose.foundation.text.") && RAW_TEXT.contains(shortName(fq)))
                    report(call, "UI02", fq);
                else if (RAW_STYLE.contains(fq) && !nestedType && !importedColor) report(call, "UI03", fq);
                else if (transition(fq)) report(call, "UI06", fq);
                for (var arg : call.getValueArguments()) {
                    if ("indication".equals(arg.getArgumentName() == null ? "" : arg.getArgumentName().getAsName().asString()) &&
                        arg.getArgumentExpression() != null && arg.getArgumentExpression().getText().equals("null"))
                        report(arg.asElement(), "UI05", "indication = null");
                }
            }
            super.visitCallExpression(call);
        }

        @Override public void visitSimpleNameExpression(KtSimpleNameExpression expression) {
            String name = expression.getReferencedName();
            String imported = names.get(name);
            if (imported != null && imported.startsWith("androidx.compose.ui.graphics.Color.") &&
                PALETTE.contains(shortName(imported))) {
                report(expression, "UI03", imported);
            }
            if ("AuroraInternalApi".equals(name) && imported == null &&
                (stars.contains("ru.aequicor.uikit.tokens") ||
                    expression.getParent().getText().startsWith("ru.aequicor.uikit.tokens.AuroraInternalApi"))) {
                report(expression, "UI07", "AuroraInternalApi");
            }
            super.visitSimpleNameExpression(expression);
        }

        @Override public void visitDotQualifiedExpression(KtDotQualifiedExpression dot) {
            String field = dot.getSelectorExpression() instanceof KtNameReferenceExpression ref ? ref.getReferencedName() : "";
            if (!field.isEmpty()) {
                String left = dot.getReceiverExpression().getText();
                String receiver = resolve(left);
                String unit = shortName(resolve(field));
                String literal = left;
                if (unit.equals("dp") || unit.equals("sp")) {
                    while (literal.startsWith("(") && literal.endsWith(")")) {
                        literal = literal.substring(1, literal.length() - 1).trim();
                    }
                }
                if (NUMBER.matcher(literal).matches() && (unit.equals("dp") || unit.equals("sp")))
                    report(dot, "UI04", left + "." + unit);
                else if ((receiver.equals("androidx.compose.ui.graphics.Color") ||
                          receiver.equals("androidx.compose.ui.graphics.Color.Companion")) && PALETTE.contains(field))
                    report(dot, "UI03", "Color." + field);
                else if (foreign(receiver) && !receiver.contains("(")) report(dot, "UI01", receiver + "." + field);
            }
            super.visitDotQualifiedExpression(dot);
        }

        @Override public void visitBinaryExpression(KtBinaryExpression expr) {
            if ("provides".equals(expr.getOperationReference().getText()) && expr.getLeft() != null &&
                resolve(expr.getLeft().getText()).endsWith(".LocalIndication")) report(expr, "UI05", "LocalIndication");
            super.visitBinaryExpression(expr);
        }

        @Override public void visitCallableReferenceExpression(KtCallableReferenceExpression ref) {
            String fq = resolve(ref.getCallableReference().getReferencedName());
            if (foreign(fq) || RAW_STYLE.contains(fq)) report(ref, foreign(fq) ? "UI01" : "UI03", fq);
            super.visitCallableReferenceExpression(ref);
        }
    }
}
