import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.security.SecureRandom;
import java.util.HexFormat;

// Local development only. Doesn't print passwords or change existing settings.
class LocalEnv {
    private static String nextSecret(SecureRandom rng) {
        byte[] bytes = new byte[24];
        rng.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
    public static void main(String[] args) throws Exception {
        Path root = Path.of("").toAbsolutePath();
        if (!Files.isRegularFile(root.resolve("compose.yaml"))) {
            throw new IllegalStateException("Run in the MOA project root with compose.yaml");
        }
        Path out = root.resolve(".env");
        if (Files.exists(out, LinkOption.NOFOLLOW_LINKS)) {
            System.out.println(".env already exists. Kept unchanged.");
            return;
        }
        SecureRandom rng = new SecureRandom();
        String body = "MYSQL_PORT=13306\nMYSQL_DATABASE=moa_local\nMYSQL_USER=moa_app\n" +
                      "MYSQL_PASSWORD=" + nextSecret(rng) + "\n" +
                      "MYSQL_ROOT_PASSWORD=" + nextSecret(rng) + "\n" +
                      "MOA_LOCAL_USER_PASSWORD=" + nextSecret(rng) + "\n";
        if (Files.getFileStore(root).supportsFileAttributeView(PosixFileAttributeView.class)) {
            var perms = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"));
            try (var ch = Files.newByteChannel(out, java.util.Set.of(StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE), perms);
                 var writer = java.nio.channels.Channels.newWriter(ch, StandardCharsets.UTF_8)) {
                writer.write(body);
            }
        } else {
            Files.writeString(out, body, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        }
        System.out.println("Created local .env. Keep it private and out of Git.");
    }
}
