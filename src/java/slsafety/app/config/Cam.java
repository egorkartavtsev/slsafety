package slsafety.app.config;
import java.io.Serializable;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.json.JSONObject;
public class Cam implements Serializable {
    private static final long serialVersionUID = 1L;
    public int cam_id;
    public String name;
    public String comment;
    public String mk;
    public String mk_hash;
    public String host;
    public String user;
    public String pass;
    public boolean standby;
    public int site_id;
    public int va_id = 0;
    public Cam() {
        this.cam_id = 0;
    }
    public Cam(int id) {
        this.cam_id = id;
    }
    public void get(JSONObject jcam) {
        cam_id = jcam.getInt("id");
        name = jcam.getString("name");
        comment = Config.get(jcam, "comment", "");
        mk = Config.get(jcam, "mk", "");
        mk_hash = Config.get(jcam, "mkHash", "");
        host = Config.get(jcam, "host", "");
        user = Config.get(jcam, "user", "");
        pass = Config.get(jcam, "pass", "");
        site_id = Config.get(jcam, "site_id", 0);
        standby = Config.get(jcam, "standby", false);
        va_id = Config.get(jcam, "va_id", 0);
    }
    public void put(JSONObject jcam) {
        jcam.put("id", cam_id);
        jcam.put("name", name);
        jcam.put("comment", comment);
        jcam.put("mkHash", mk_hash);
        jcam.put("mk", mk);
        jcam.put("host", host);
        jcam.put("user", user);
        jcam.put("pass", pass);
        jcam.put("site_id", site_id);
        jcam.put("standby", standby);
        jcam.put("va_id", va_id);
    }
    public void load(ResultSet rs) throws SQLException {
        cam_id = rs.getInt("cam_id");
        name = rs.getString("name");
        mk = rs.getString("mk");
        mk_hash = rs.getString("mk_hash");
        host = rs.getString("host");
        user = rs.getString("user");
        pass = rs.getString("pass");
        site_id = rs.getInt("site_id");
        standby = rs.getBoolean("standby");
        va_id = rs.getInt("va_id");
    }
}
