package slsafety.web.users;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import slsafety.web.BasePage;
@AuthorizeInstantiation(Roles.ADMIN)
public final class UsersPage extends BasePage {
    private static final long serialVersionUID = 1L;
    public UsersPage(PageParameters params) {
		super(params);
        add(new UsersPanel("usersPanel"));
    }
}
