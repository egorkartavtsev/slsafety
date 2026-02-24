package slsafety.web.login;
import java.security.Principal;
import java.util.regex.Pattern;
import javax.servlet.http.HttpServletRequest;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.PasswordTextField;
import org.apache.wicket.markup.html.form.RequiredTextField;
import org.apache.wicket.markup.html.panel.FeedbackPanel;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.http.WebRequest;
import org.apache.wicket.validation.IValidatable;
import org.apache.wicket.validation.IValidator;
import org.apache.wicket.validation.ValidationError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.app.Cookies;
import slsafety.app.Session;
import slsafety.web.list.ListPage;
public final class LoginPanel extends Panel {
    public static final Logger logger = LoggerFactory.getLogger(LoginPanel.class);
    public class LoginValidator implements IValidator<String> {
        private final String LOGIN_PATTERN = "(.{1,20})";
        private final Pattern pattern;
        public LoginValidator() {
            pattern = Pattern.compile(LOGIN_PATTERN);
        }
        @Override
        public void validate(IValidatable<String> validatable) {
            final String login = validatable.getValue();
            if (pattern.matcher(login).matches() == false) {
                error(validatable, "LoginValidator.badLogin");
            }
        }
        private void error(IValidatable<String> validatable, String errorKey) {
            ValidationError error = new ValidationError();
            error.addKey(errorKey);
            validatable.error(error);
        }
    }
    public class PasswordValidator implements IValidator<String> {
        private final String PASSWORD_PATTERN = "(.{6,20})";
        private final Pattern pattern;
        public PasswordValidator() {
            pattern = Pattern.compile(PASSWORD_PATTERN);
        }
        @Override
        public void validate(IValidatable<String> validatable) {
        }
        private void error(IValidatable<String> validatable, String errorKey) {
            ValidationError error = new ValidationError();
            error.addKey(errorKey);
            validatable.error(error);
        }
    }
    private class LoginForm extends Form {
        private final RequiredTextField<String> login;
        private final PasswordTextField password;
        private final FeedbackPanel feedback;
        public LoginForm(String name) {
            super(name);
            String lastUser = Cookies.getLastUser();
            login = new RequiredTextField<>("login", Model.of(lastUser));
            login.add(new LoginValidator()).setOutputMarkupId(true);
            password = new PasswordTextField("password", Model.of(""));
            password.add(new PasswordValidator()).setRequired(false);
            add(feedback = new FeedbackPanel("feedback"));
            add(login);
            add(password);
        }
        @Override
        public void onSubmit() {
            Session s = Session.get(this);
            if (s.open(login.getModelObject(), password.getModelObject())) {
                setResponsePage(ListPage.class);
            } else {
                error(getString("LoginPanel.loginError"));
            }
        }
    }
    public LoginPanel(String id) {
        super(id);
    }
    @Override
    public void onInitialize() {
        super.onInitialize();
        add(new LoginForm("loginForm"));
    }
}
