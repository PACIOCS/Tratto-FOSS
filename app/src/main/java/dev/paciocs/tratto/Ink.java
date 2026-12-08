package dev.paciocs.tratto;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Versione libera (F-Droid): il riconoscimento della scrittura a mano richiede librerie
 * proprietarie e qui non è incluso; le funzioni che ne dipendono restano nascoste.
 * L'indice per la ricerca contiene solo il testo scritto da tastiera.
 */
public final class Ink {
    private Ink() {}

    public interface Callback { void done(String text, Exception error); }

    private static final String HEADER = "#text1\n";
    private static final ExecutorService INDEXER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "text-index");
        t.setPriority(Thread.MIN_PRIORITY);
        t.setDaemon(true);
        return t;
    });

    /** Sempre false: in questa versione non c'è il riconoscimento della scrittura. */
    public static boolean available(Context ctx) { return false; }

    public static void ensureModel(Context ctx, Consumer<Boolean> ready) {
        if (ready != null) ready.accept(false);
    }

    public static void recognize(Context ctx, List<Stroke> strokes, Callback cb) {
        if (cb != null) cb.done(null, new UnsupportedOperationException("Riconoscimento non disponibile"));
    }

    /** Salva in ink.txt il testo digitato della nota (per la ricerca). Va chiamata sul thread che possiede note.pages. */
    public static void indexNote(Context ctx, Note note) {
        if (note == null || note.pages == null || note.dir == null) return;
        final ArrayList<String> pages = new ArrayList<>();
        for (Page p : note.pages) {
            StringBuilder page = new StringBuilder();
            for (Item it : p.items) {
                if (!(it instanceof TextItem)) continue;
                String s = ((TextItem) it).text;
                if (s == null || s.trim().isEmpty()) continue;
                if (page.length() > 0) page.append('\n');
                page.append(s.trim());
            }
            if (page.length() > 0) pages.add(page.toString());
        }
        final File out = note.file("ink.txt");
        INDEXER.execute(() -> {
            try {
                String text = HEADER + String.join("\n\n", pages);
                if (out.exists() && text.equals(new String(Files.readAllBytes(out.toPath()), StandardCharsets.UTF_8))) return;
                File tmp = new File(out.getParentFile(), out.getName() + ".tmp");
                try (FileOutputStream fos = new FileOutputStream(tmp);
                     Writer w = new OutputStreamWriter(fos, StandardCharsets.UTF_8)) {
                    w.write(text);
                    w.flush();
                    fos.getFD().sync();
                }
                Files.move(tmp.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Throwable t) {
                // best-effort: si riproverà al prossimo salvataggio
            }
        });
    }

    /** Testo salvato in ink.txt (senza intestazione), oppure "". */
    public static String indexedText(Note note) {
        if (note == null || note.dir == null) return "";
        File f = note.file("ink.txt");
        if (!f.exists()) return "";
        try {
            String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            if (s.startsWith("#")) {
                int nl = s.indexOf('\n');
                s = nl < 0 ? "" : s.substring(nl + 1);
            }
            return s;
        } catch (Exception e) {
            return "";
        }
    }
}
