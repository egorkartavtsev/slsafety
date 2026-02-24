package slsafety.app.config;
import java.io.Serializable;
import org.json.JSONObject;
public class Site implements Serializable {
    private static final long serialVersionUID = 1L;
    public int id;
    public String name;
    public Site() {
        this.id = 0;
    }
    public Site(int id) {
        this.id = id;
    }
    public Site(int id, String name) {
        this.id = id;
        this.name = name;
    }
    public void get(JSONObject jcam) {
        id = jcam.getInt("id");
        name = jcam.getString("name");
    }
    public void put(JSONObject jcam) {
        jcam.put("id", id);
        jcam.put("name", name);
    }
}
