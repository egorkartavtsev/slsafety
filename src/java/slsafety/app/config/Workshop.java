package slsafety.app.config;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Iterator;
import org.json.JSONArray;
import org.json.JSONObject;
public class Workshop implements Serializable {
    private static final long serialVersionUID = 1L;
    public int id;
    public String name;
    public Sites sites = new Sites();
    public Workshop() {
        this.id = 0;
    }
    public Workshop(int id) {
        this.id = id;
    }
    public Workshop(int id, String name) {
        this.id = id;
        this.name = name;
    }
    public void get(JSONObject jws) {
        id = jws.getInt("id");
        name = jws.getString("name");
        if (jws.has("sites")) {
            JSONArray jsites = jws.getJSONArray("sites");
            sites.get(jsites);
        }
    }
    public void put(JSONObject jws) {
        jws.put("id", id);
        jws.put("name", name);
        JSONArray jsites = new JSONArray();
        sites.put(jsites);
        jws.put("sites", jsites);
    }
}
