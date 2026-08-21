package ticket.booking.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class LocalDbUtil {

    private static final Path[] DB_ROOTS = new Path[]{
            Paths.get("app", "src", "main", "java", "ticket", "booking", "localDB"),
            Paths.get("src", "main", "java", "ticket", "booking", "localDB")
    };

    private LocalDbUtil() {
    }

    public static File resolveDbFile(String fileName) throws IOException {
        for (Path dbRoot : DB_ROOTS) {
            Path candidate = dbRoot.resolve(fileName);
            if (Files.exists(candidate)) {
                return candidate.toFile();
            }
        }

        Path defaultPath = DB_ROOTS[0].resolve(fileName);
        Path parent = defaultPath.getParent();
        if (parent != null && Files.notExists(parent)) {
            Files.createDirectories(parent);
        }
        return defaultPath.toFile();
    }
}
