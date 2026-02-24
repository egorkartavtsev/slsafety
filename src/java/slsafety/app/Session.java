package slsafety.app;
import java.util.ArrayList;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.wicket.Component;
import org.apache.wicket.authroles.authentication.AuthenticatedWebSession;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import org.apache.wicket.request.Request;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.app.config.Config;
public class Session extends AuthenticatedWebSession {
    public static final Logger logger = LoggerFactory.getLogger(Session.class);
    public static final String ATTR_USER = "user_info";
    AuthUser user;
    public Session(Request request) {
        super(request);
        user = new AuthUser();
    }
    public static Session get(Component component) {
        return (Session) component.getSession();
    }
    @Override
    public void onInvalidate() {
        user.getRoles().clear();
    }
    void addRoles(Roles roles, boolean admin, boolean wsAdmin) {
        roles.add(Roles.USER);
        if (admin) {
            roles.add(Roles.ADMIN);
        } else if(wsAdmin) {
            roles.add(AuthUser.ROLE_WS_ADMIN);
        }
    }
    public AuthUser getAuthUser(String userName, String password) {
        String md5 = DigestUtils.md5Hex(password);
        Config config = TheApp.getTheApp().getConfig();
        synchronized (config) {
            ArrayList<slsafety.app.config.User> users = config.users.users;
            if (password == null) {
                password = "";
            }
            for (slsafety.app.config.User user : users) {
                if (user.name.equals(userName)) {
                    if (user.pass.equals(md5)) {
                        Roles roles = new Roles();
                        addRoles(roles, user.sysAdmin, user.wsAdmin);
                        AuthUser authUser = new AuthUser(user.name, user.sites, roles);
                        return authUser;
                    }
                    break;
                }
            }
            return null;
        }
    }
    @Override
    public boolean authenticate(String userName, String password) {
        user = getAuthUser(userName, password);
        if (user == null) {
            return false;
        }
        setAttribute(ATTR_USER, user);
        return true;
    }
    @Override
    public Roles getRoles() {
        return user.getRoles();
    }
    public ArrayList<Integer> getSites() {
        return user.getSites();
    }
    public AuthUser getUser() {
        return user;
    }
    public boolean open(String login, String password) {
        if (signIn(login, password)) {
                return true;
        }
        return false;
    }
    public boolean isOpen() {
        return isSignedIn();
    }
    public void close() {
        invalidate();
    }
}
