package slsafety.app.config;
import java.io.Serializable;
import org.json.JSONObject;
public class Email implements Serializable {
    private static final long serialVersionUID = 1L;
    public String host;
    public Integer port;
    public String from;
    public String login;
    public String password;
    public String subject;
    public boolean addImage;
    public void get(JSONObject j) {
        host = j.getString("host");
        port = j.optInt("port", 587);
        from = j.getString("from");
        login = j.getString("login");
        password = j.getString("password");
        addImage = j.optBoolean("addImage", false);
    }
    public void put(JSONObject j) {
        j.put("host", host);
        j.put("port", port);
        j.put("from", from);
        j.put("login", login);
        j.put("password", password);
        j.put("addImage", addImage);
    }
}
