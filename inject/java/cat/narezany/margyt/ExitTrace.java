package cat.narezany.margyt;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

final class ExitTrace {
    private static final int MOST = 3 * 1024 * 1024, KEPT = 9000;

    private ExitTrace() {}

    static String read(InputStream in, boolean anr) throws Exception {
        if (in == null) return "";
        try (InputStream from = in) {
            ByteArrayOutputStream all = new ByteArrayOutputStream();
            byte[] block = new byte[16384];
            int n;
            while ((n = from.read(block)) != -1 && all.size() < MOST) all.write(block, 0, n);
            return anr ? main(all.toString("UTF-8")) : names(all.toByteArray());
        }
    }

    static String main(String trace) {
        StringBuilder out = new StringBuilder();
        for (String line : trace.split("\n"))
            if (line.startsWith("Heap:") || line.startsWith("Total blocking GC") || line.startsWith("Total GC count") || line.startsWith("Total time waiting for GC")) out.append(line).append('\n');
        int at = trace.indexOf("\"main\" ");
        if (at >= 0) {
            int end = trace.indexOf("\n\n", at);
            out.append(trace, at, end < 0 ? Math.min(trace.length(), at + KEPT) : Math.min(end, at + KEPT)).append('\n');
        }
        java.util.regex.Matcher held = java.util.regex.Pattern.compile("held by thread (\\d+)").matcher(out);
        if (held.find()) {
            int owner = trace.indexOf(" tid=" + held.group(1) + " ");
            int from = owner < 0 ? -1 : trace.lastIndexOf('\n', owner) + 1;
            if (from >= 0) {
                int end = trace.indexOf("\n\n", from);
                out.append(trace, from, end < 0 ? Math.min(trace.length(), from + 4000) : Math.min(end, from + 4000)).append('\n');
            }
        }
        return out.toString();
    }

    static String names(byte[] tombstone) {
        java.util.LinkedHashSet<String> found = new java.util.LinkedHashSet<>();
        StringBuilder run = new StringBuilder();
        for (byte one : tombstone) {
            if (one >= 32 && one < 127) { run.append((char) one); continue; }
            String said = run.toString();
            run.setLength(0);
            if (said.length() < 6 || said.length() > 400) continue;
            if ((said.contains("::") || said.endsWith(".so") || said.startsWith("SIG") || said.startsWith("cat.narezany") || said.contains("abort")) && found.size() < 70) found.add(said);
        }
        return String.join("\n", found);
    }
}
