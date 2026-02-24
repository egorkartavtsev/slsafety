package slsafety.web.logout;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import slsafety.app.Session;
import slsafety.web.BasePage;
import slsafety.web.login.LoginPage;
public final class LogoutPage extends BasePage {
    private static final long serialVersionUID = 1L;
    public LogoutPage(PageParameters params) {
        super(params);
        Session.get(this).close();
        setResponsePage(LoginPage.class);
    }
}
