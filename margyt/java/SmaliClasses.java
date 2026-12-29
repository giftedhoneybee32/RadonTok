import com.android.tools.smali.baksmali.Adaptors.ClassDefinition;
import com.android.tools.smali.baksmali.BaksmaliOptions;
import com.android.tools.smali.baksmali.formatter.BaksmaliWriter;
import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Keep case-sensitive DEX names off the filesystem and assemble only edited classes. */
class SmaliClasses {
    public static void main(String[] args) throws Exception {
        int api = Integer.parseInt(args[1]);
        var opcodes = Opcodes.forApi(api);
        var original = DexFileFactory.loadDexFile(args[2], opcodes);
        if (args[0].equals("merge")) {
            var edits = new HashMap<String, ClassDef>();
            for (var c : DexFileFactory.loadDexFile(args[3], opcodes).getClasses())
                edits.put(c.getType(), c);
            var pool = new DexPool(opcodes);
            for (var c : original.getClasses()) {
                var edited = edits.remove(c.getType());
                pool.internClass(edited == null ? c : edited);
            }
            if (!edits.isEmpty()) throw new IllegalStateException("Unknown classes " + edits.keySet());
            var out = new com.android.tools.smali.dexlib2.writer.io.FileDataStore(new java.io.File(args[4]));
            try {
                pool.writeTo(out);
            } finally {
                out.close();
            }
            return;
        }
        Path root = Files.createDirectories(Path.of(args[3]));
        var options = new BaksmaliOptions();
        options.apiLevel = api;
        options.accessorComments = false;
        var digest = MessageDigest.getInstance("SHA-256");
        var owners = Set.copyOf(Arrays.asList(args).subList(4, args.length));
        for (var c : original.getClasses()) {
            if (!owners.isEmpty() && !owners.contains(c.getType()) && !calls(c, owners)) continue;
            String id = HexFormat.of().formatHex(digest.digest(c.getType().getBytes(StandardCharsets.UTF_8)));
            var definition = new ClassDefinition(options, c);
            try (var out = Files.newBufferedWriter(root.resolve(id + ".smali"), StandardOpenOption.CREATE_NEW)) {
                definition.writeTo(new BaksmaliWriter(out));
            }
            if (definition.hadValidationErrors()) throw new IllegalStateException(c.getType());
        }
    }

    private static boolean calls(ClassDef c, Set<String> owners) {
        for (var method : c.getMethods()) {
            var body = method.getImplementation();
            if (body == null) continue;
            for (var ins : body.getInstructions())
                if (ins instanceof ReferenceInstruction ref && ref.getReference() instanceof MethodReference m
                        && owners.contains(m.getDefiningClass())) return true;
        }
        return false;
    }
}
