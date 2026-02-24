package slsafety.app;
import java.io.Serializable;
import java.util.ArrayList;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import slsafety.app.config.Site;
public class AuthUser implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String ROLE_WS_ADMIN = "WS_ADMIN";
    private String login;
    private ArrayList<Integer> sites;
    private Roles roles = new Roles();
    Session session = null;
    AuthUser(String login, ArrayList<Integer> sites, Roles roles) {
        this.login = login;
        this.sites = sites;
        this.roles = roles;
    }
    AuthUser() {
    }
    public Roles getRoles() {
        return roles;
    }
    public void setRoles(Roles roles) {
        this.roles = roles;
    }
    public String getLogin() {
        return login;
    }
    public void setLogin(String login) {
        this.login = login;
    }
    public String getName() {
        return login;
    }
    public void setName(String name) {
        this.login = name;
    }
    public Session getSession() {
        return session;
    }
    public void setSession(Session session) {
        this.session = session;
    }
    public ArrayList<Integer> getSites() {
        return sites;
    }
    public boolean isAdmin() {
        return roles.hasRole(Roles.ADMIN);
    }
}
