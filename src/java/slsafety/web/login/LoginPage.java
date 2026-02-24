package slsafety.web.login;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import slsafety.web.BasePage;
public final class LoginPage extends BasePage {
    private static final long serialVersionUID = 1L;
    public LoginPage(PageParameters params) {
		super(params);
        add(new LoginPanel("login"));
    }
}
