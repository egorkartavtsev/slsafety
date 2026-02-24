package slsafety.web;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.AbstractItem;
import org.apache.wicket.markup.html.panel.Panel;
import slsafety.app.Session;
import slsafety.app.TheApp;
public class HeaderPanel extends Panel {
    public HeaderPanel(String componentName) {
        super(componentName);
        TheApp theApp = TheApp.getTheApp();
        AbstractItem menu = new AbstractItem("menu");
        add(menu);
        Session session = Session.get(this);
        menu.setVisible(session.isOpen());
        if(session.getRoles().hasRole(Roles.ADMIN)) {
            menu.add(new AttributeModifier("data-admin", "1"));
        }
    }
}
