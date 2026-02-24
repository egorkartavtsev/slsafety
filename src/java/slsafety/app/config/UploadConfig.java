package slsafety.app.config;
import java.io.Serializable;
import org.json.JSONObject;
public class UploadConfig implements Serializable {
    private static final long serialVersionUID = 1L;
    public String host;
    public String host_ctrl;
    public int project_id;
    public int scenario_id;
    public String login;
    public String password;
    public UploadConfig() {
        this.scenario_id = 0;
        this.project_id = 0;
        login = "";
        password = "";
    }
    public void get(JSONObject j) {
        project_id =  Config.get(j, "project_id", 5);
        scenario_id = Config.get(j, "scenario_id", 17);
        host =  Config.get(j, "host", "");
        host_ctrl =  Config.get(j, "host_ctrl", "");
        login =  Config.get(j, "login", "");
        password =  Config.get(j, "password", "");
    }
    public void put(JSONObject j) {
        j.put("scenario_id", scenario_id);
        j.put("project_id", project_id);
        j.put("host", host);
        j.put("host_ctrl", host_ctrl);
        j.put("login", login);
        j.put("password", password);
    }
}
