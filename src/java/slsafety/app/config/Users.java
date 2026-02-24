package slsafety.app.config;
import java.io.Serializable;
import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONObject;
import static slsafety.app.config.Config.logger;
public class Users implements Serializable {
    private static final long serialVersionUID = 1L;
    public ArrayList<User> users = new ArrayList<>();
    public int maxId = 0;
    synchronized public void get(JSONArray jusers) {
        for (int nu = 0; nu < jusers.length(); ++nu) {
            try {
                JSONObject juser = jusers.getJSONObject(nu);
                User user = new User();
                user.get(juser);
                users.add(user);
                maxId = Math.max(maxId, user.id);
            } catch (Exception ex) {
                logger.debug("invalid User item");
            }
        }
        if (users.isEmpty()) {
            User user = getNew();
            user.getDefault();
            users.add(user);
            logger.info("empty user list. adding user admin");
        }
    }
    synchronized public User getNew() {
        return new User(++maxId);
    }
    public void put(JSONArray jusers) {
        for (User user : users) {
            JSONObject juser = new JSONObject();
            user.put(juser);
            jusers.put(juser);
        }
    }
}
