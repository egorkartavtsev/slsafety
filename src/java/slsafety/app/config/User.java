package slsafety.app.config;
import java.io.Serializable;
import java.util.ArrayList;
import org.apache.commons.codec.digest.DigestUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import static slsafety.app.config.Config.logger;
public class User implements Serializable {
    private static final long serialVersionUID = 1L;
    public int id;
    public String name;
    public String pass;
    public String email;
    public boolean sysAdmin = false;
    public boolean wsAdmin = false;
    public ArrayList<Integer> sites = new ArrayList<>();
    public User() {
        this.id = 0;
    }
    public User(int id) {
        this.id = id;
    }
    public void get(JSONObject juser) {
        id = juser.getInt("id");
        name = juser.getString("name");
        pass = juser.getString("pass");
        email = juser.optString("email");
        sysAdmin = juser.getBoolean("admin");
        wsAdmin = false;
        if(juser.has("wsAdmin"))
            wsAdmin = juser.getBoolean("wsAdmin");
        sites = new ArrayList<>();
        JSONArray jsites = juser.getJSONArray("sites");
        for (int n = 0; n < jsites.length(); ++n) {
            try {
                int site = jsites.getInt(n);
                sites.add(site);
            } catch (Exception ex) {
                logger.debug("invalid sites item");
            }
        }
    }
    public void getDefault() {
        name = "admin";
        pass = DigestUtils.md5Hex("admin");
        sysAdmin = true;
    }
    public void put(JSONObject juser) {
        juser.put("id", id);
        juser.put("name", name);
        juser.put("pass", pass);
        juser.put("email", email);
        juser.put("admin", sysAdmin);
        juser.put("wsAdmin", wsAdmin);
        juser.put("sites", sites);
    }
}
