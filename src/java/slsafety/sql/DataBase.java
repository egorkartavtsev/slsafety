package slsafety.sql;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import org.apache.commons.dbcp2.BasicDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.api.EventData;
import slsafety.app.config.Cam;
public class DataBase {
    public static final Logger logger = LoggerFactory.getLogger(DataBase.class);
    static BasicDataSource dataSource;
    public static void init() {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (Exception ex) {
            logger.error("", ex);
        }
        BasicDataSource ds = new BasicDataSource();
        String url = "jdbc:sqlite:C:/slsafety/slsafety.db";
        ds.setUrl(url);
        ds.setMinIdle(1);
        ds.setMaxTotal(5);
        ds.setMaxOpenPreparedStatements(10);
        try {
            if(dataSource != null)
                dataSource.close();
            dataSource = ds;
        } catch (SQLException ex) {
            logger.error("", ex);
        }
    }
    public static java.sql.Connection getConn() throws SQLException {
        Connection conn = dataSource.getConnection();
        conn.setAutoCommit(true);
        return conn;
    }
    public static boolean createTables() {
        try(Connection conn = DataBase.getConn()) {
            String sql = "PRAGMA encoding=\"UTF-8\"";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                stm.execute();
            }
            sql = "SELECT * FROM params LIMIT 1";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                stm.execute();
                return false;
            } catch(SQLException ex) {
            }
            sql = "CREATE TABLE IF NOT EXISTS cams ("
                    + " cam_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " name TEXT,"
                    + " comment TEXT,"
                    + " mk TEXT,"
                    + " mk_hash TEXT,"
                    + " site_id INTEGER)";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                stm.execute();
            }
            sql = "CREATE UNIQUE INDEX IF NOT EXISTS cams_mk_idx ON cams (mk);";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                stm.execute();
            }
            sql = "CREATE TABLE IF NOT EXISTS events ("
                    + " event_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " time INTEGER,"
                    + " cam_id INTEGER,"
                    + " x INTEGER,"
                    + " y INTEGER,"
                    + " w INTEGER,"
                    + " h INTEGER)";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                stm.execute();
            }
            sql = "CREATE TABLE IF NOT EXISTS reactions ("
                    + " reaction_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " name TEXT NOT NULL,"
                    + " comment TEXT)";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                stm.execute();
            }
            sql = "CREATE UNIQUE INDEX IF NOT EXISTS reactions_name ON reactions (name);";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                stm.execute();
            }
            sql = "CREATE TABLE IF NOT EXISTS params ("
                    + " param TEXT PRIMARY KEY,"
                    + " value TEXT)";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                stm.execute();
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
        return true;
    }
    public static void checkFields() {
        checkField("cams", "va_id", "integer");
    }
    public static void checkField(String table, String field, String type) {
        String sql = String.format("select %s from %s limit 1", field, table);
        try(Connection conn = DataBase.getConn()) {
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                ResultSet rs = stm.executeQuery();
            } catch(SQLException ex) {
                sql = String.format("alter table %s add column %s %s", table, field, type);
                try(PreparedStatement stm = conn.prepareStatement(sql)) {
                    stm.execute();
                }
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
    }
    public static void storeEventsAndCams(ArrayList<EventData> events, ArrayList<Cam> cams) {
        try(Connection conn = DataBase.getConn()) {
            try(PreparedStatement stm = conn.prepareStatement("DELETE FROM cams;")) {
                stm.execute();
            }
            try(PreparedStatement stm = conn.prepareStatement("DELETE FROM sqlite_sequence WHERE name='cams';")) {
                stm.execute();
            }
            try(PreparedStatement stm = conn.prepareStatement("DELETE FROM events;")) {
                stm.execute();
            }
            try(PreparedStatement stm = conn.prepareStatement("DELETE FROM sqlite_sequence WHERE name='events';")) {
                stm.execute();
            }
            String sql;
            sql = "INSERT INTO cams (cam_id, name, mk, mk_hash, comment, site_id) VALUES (?, ?, ?, ?, ?, ?)";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                for(Cam cam : cams) {
                    stm.clearParameters();
                    int n = 0;
                    stm.setInt(++n, cam.cam_id);
                    stm.setString(++n, cam.name);
                    stm.setString(++n, cam.mk);
                    stm.setString(++n, cam.mk_hash);
                    stm.setString(++n, cam.comment);
                    stm.setInt(++n, cam.site_id);
                    stm.execute();
                }
            }
            sql = "INSERT INTO events (cam_id, time) VALUES (?, ?)";
            try(PreparedStatement stm = conn.prepareStatement(sql)) {
                for(EventData event : events) {
                    stm.clearParameters();
                    int n = 0;
                    stm.setInt(++n, event.cam_id);
                    stm.setLong(++n, event.time);
                    stm.execute();
                }
            }
        } catch(SQLException ex) {
            logger.error("", ex);
        }
    }
    public static void exec(Connection conn, String sql) throws SQLException {
        try(PreparedStatement stm = conn.prepareStatement(sql)) {
            stm.execute();
        }
    }
}
