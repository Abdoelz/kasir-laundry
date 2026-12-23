package id.laundry.storage;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class DatabaseConfig {
    private String mode = "mysql";
    private String host = "127.0.0.1";
    private int port = 3306;
    private String database = "kasir_laundry";
    private String user = "root";
    private String password = "";

    public static DatabaseConfig load(Path baseDir) {
        DatabaseConfig cfg = new DatabaseConfig();
        Path file = configFile(baseDir);
        if (!Files.exists(file)) {
            return cfg;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            props.load(in);
            cfg.setMode(props.getProperty("db.mode", cfg.mode));
            cfg.setHost(props.getProperty("db.host", cfg.host));
            String portStr = props.getProperty("db.port", String.valueOf(cfg.port)).trim();
            try {
                cfg.setPort(Integer.parseInt(portStr));
            } catch (NumberFormatException ignored) {
            }
            cfg.setDatabase(props.getProperty("db.name", cfg.database));
            cfg.setUser(props.getProperty("db.user", cfg.user));
            cfg.setPassword(props.getProperty("db.password", cfg.password));
        } catch (IOException ignored) {
        }
        return cfg;
    }

    public void save(Path baseDir) throws IOException {
        Path file = configFile(baseDir);
        if (file.getParent() != null && !Files.exists(file.getParent())) {
            Files.createDirectories(file.getParent());
        }
        Properties props = new Properties();
        props.setProperty("db.mode", mode);
        props.setProperty("db.host", host);
        props.setProperty("db.port", String.valueOf(port));
        props.setProperty("db.name", database);
        props.setProperty("db.user", user);
        props.setProperty("db.password", password);
        try (OutputStream out = Files.newOutputStream(file)) {
            props.store(out, "Konfigurasi Database Kasir Laundry (Laragon / HeidiSQL)");
        }
    }

    public static Path configFile(Path baseDir) {
        return baseDir.resolve("config").resolve("db.properties");
    }

    public String getServerJdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port
                + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta&characterEncoding=UTF-8";
    }

    public String getDatabaseJdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Jakarta&characterEncoding=UTF-8";
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = (mode == null || mode.trim().isEmpty()) ? "mysql" : mode.trim().toLowerCase();
    }

    public boolean isMySqlMode() {
        return "mysql".equalsIgnoreCase(mode);
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = (host == null || host.trim().isEmpty()) ? "127.0.0.1" : host.trim();
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = (port <= 0 || port > 65535) ? 3306 : port;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = (database == null || database.trim().isEmpty()) ? "kasir_laundry" : database.trim();
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = (user == null) ? "root" : user.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = (password == null) ? "" : password;
    }
}
