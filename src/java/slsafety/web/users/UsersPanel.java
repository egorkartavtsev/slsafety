package slsafety.web.users;
import java.util.ArrayList;
import java.util.Collections;
import org.apache.commons.codec.digest.DigestUtils;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.attributes.AjaxRequestAttributes;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxSubmitLink;
import slsafety.app.Session;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.HiddenField;
import org.apache.wicket.markup.html.form.Radio;
import org.apache.wicket.markup.html.form.RadioGroup;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.list.AbstractItem;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.markup.repeater.RepeatingView;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.IRequestParameters;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.util.string.StringValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.app.TheApp;
import slsafety.app.config.Config;
import slsafety.app.config.Site;
import slsafety.app.config.User;
import slsafety.app.config.Workshop;
public class UsersPanel extends Panel {
    public static final int ROLE_OPER = 0;
    public static final int ROLE_SYS_ADMIN = 1;
    public static final int ROLE_WS_ADMIN = 2;
    static final Logger logger = LoggerFactory.getLogger(UsersPanel.class);
    public UsersPanel(String id) {
        super(id);
        Session session = Session.get(this);
        Config config = TheApp.getTheApp().getConfig();
        synchronized (config) {
            ArrayList<User> users = config.users.users;
            Collections.sort(users, (User left, User right) -> left.name.compareTo(right.name));
            RepeatingView view = new RepeatingView("user");
            add(view);
            for (User user : users) {
                AbstractItem viewItem = new AbstractItem(view.newChildId());
                Label name = new Label("name", user.name);
                name.add(new AttributeModifier("data-id", user.id));
                name.add(new AttributeModifier("data-email", user.email));
                name.add(new AttributeModifier("data-role",
                        user.sysAdmin ? ROLE_SYS_ADMIN
                                : (user.wsAdmin ? ROLE_WS_ADMIN : ROLE_OPER)));
                name.add(new AttributeModifier("data-sites", user.sites));
                viewItem.add(name);
                Label role = new Label("role", user.sysAdmin ? "Администратор"
                        : (user.wsAdmin ? "Начальник цеха" : "Оператор"));
                viewItem.add(role);
                view.add(viewItem);
            }
        }
        AjaxLink delUser = new AjaxLink("delUser") {
            @Override
            public void onClick(AjaxRequestTarget art) {
                StringValue val = getRequest().getRequestParameters().getParameterValue("id");
                String str = val.toString();
                if (!str.isEmpty() && !"0".equals(str)) {
                    delUser(Integer.parseInt(str));
                    setResponsePage(UsersPage.class);
                }
            }
            @Override
            protected void updateAjaxAttributes(AjaxRequestAttributes attributes) {
                super.updateAjaxAttributes(attributes);
                attributes.getDynamicExtraParameters().add(
                        "return { id: getCurId() };"
                );
            }
        };
        add(delUser);
        add(new EditForm("form"));
    }
    static class EditForm extends Form {
        public EditForm(String id) {
            super(id);
            HiddenField<Integer> idField = new HiddenField<>("dlgId", Model.of(0));
            TextField<String> nameField = new TextField<>("dlgName", Model.of(""));
            TextField<String> passField = new TextField<>("dlgPass", Model.of(""));
            TextField<String> emailField = new TextField<>("dlgEmail", Model.of(""));
            RadioGroup<Integer> roleChoice = new RadioGroup<>("dlgRole", Model.of(ROLE_OPER));
            add(roleChoice);
            roleChoice.add(new Radio("1", Model.of(1)).add(AttributeModifier.append("data-val", 1)));
            roleChoice.add(new Radio("2", Model.of(2)).add(AttributeModifier.append("data-val", 2)));
            roleChoice.add(new Radio("0", Model.of(0)).add(AttributeModifier.append("data-val", 0)));
            add(idField);
            add(nameField);
            add(passField);
            add(emailField);
            RepeatingView view = new RepeatingView("loc-item");
            add(view);
            for(Workshop ws : TheApp.getTheApp().config.workshops.workshops) {
                AbstractItem item = new AbstractItem(view.newChildId());
                view.add(item);
                item.add(new Label("ws-name", ws.name));
                RepeatingView sites = new RepeatingView("sites");
                item.add(sites);
                for(Site site : ws.sites.sites) {
                    AbstractItem siteItem = new AbstractItem(sites.newChildId());
                    sites.add(siteItem);
                    siteItem.add(new Label("site-name", site.name));
                    AbstractItem cb = new AbstractItem("site-cb");
                    cb.add(new AttributeModifier("data-id", site.id));
                    siteItem.add(cb);
                }
            }
            add(new AjaxSubmitLink("submit") {
                @Override
                protected void onSubmit(AjaxRequestTarget art, Form form) {
                    IRequestParameters params = RequestCycle.get().getRequest().getRequestParameters();
                    ArrayList<Integer> sites = new ArrayList<Integer>();
                    StringValue sitesVal = params.getParameterValue("dlgSites");
                    int role = (Integer)roleChoice.getModelObject();
                    if(sitesVal != null && !sitesVal.isEmpty()) {
                        String[] sitesStr = sitesVal.toString().split(",");
                        for (String number : sitesStr) {
                            sites.add(Integer.parseInt(number.trim()));
                        }
                    }
                    int id = idField.getModelObject();
                    String name = nameField.getModelObject();
                    String pass = passField.getModelObject();
                    String email = emailField.getModelObject();
                    if (name == null || name.trim().isEmpty()) {
                        art.appendJavaScript("alert('Необходимо указать имя');");
                        return;
                    }
                    if (id == 0 && (pass == null || pass.trim().isEmpty())) {
                        art.appendJavaScript("alert('Необходимо указать пароль');");
                        return;
                    }
                    Config config = TheApp.getTheApp().getConfig();
                    synchronized (config) {
                        ArrayList<User> users = config.users.users;
                        User curUser = null;
                        for (User user : users) {
                            if (user.id == id) {
                                curUser = user;
                            } else if (user.name.equals(name)) {
                                art.appendJavaScript("alert('Такое имя уже существует');");
                                return;
                            }
                        }
                        if (curUser == null) {
                            users.add(curUser = config.users.getNew());
                        }
                        curUser.name = name.trim();
                        if (pass != null) {
                            curUser.pass = DigestUtils.md5Hex(pass.trim());
                        }
                        curUser.email = email == null ? email : email.trim();
                        curUser.sysAdmin = (role == ROLE_SYS_ADMIN);
                        curUser.wsAdmin = (role == ROLE_WS_ADMIN);
                        curUser.sites = sites;
                        config.save();
                    }
                    setResponsePage(UsersPage.class);
                }
            });
        }
    }
    void delUser(int id) {
        Config config = TheApp.getTheApp().getConfig();
        synchronized (config) {
            ArrayList<User> users = config.users.users;
            for (int n = 0; n < users.size(); ++n) {
                if (users.get(n).id == id) {
                    users.remove(n);
                    config.save();
                    break;
                }
            }
        }
    }
}
