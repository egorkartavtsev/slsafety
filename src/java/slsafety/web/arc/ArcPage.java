package slsafety.web.arc;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import slsafety.app.AuthUser;
import slsafety.web.BasePage;
@AuthorizeInstantiation({Roles.ADMIN, AuthUser.ROLE_WS_ADMIN})
public class ArcPage extends BasePage {
    public ArcPage(PageParameters params) {
        super(params);
        add(new ArcPanel("arcPanel"));
    }
}
