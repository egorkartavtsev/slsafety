package slsafety.web.reactions;
import slsafety.app.Session;
import org.apache.wicket.authroles.authorization.strategies.role.Roles;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import slsafety.app.TheApp;
import slsafety.app.config.Reaction;
import slsafety.web.BasePage;
import java.util.ArrayList;
import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.attributes.AjaxRequestAttributes;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxSubmitLink;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.HiddenField;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.list.AbstractItem;
import org.apache.wicket.markup.repeater.RepeatingView;
import org.apache.wicket.model.Model;
import org.apache.wicket.util.string.StringValue;
@AuthorizeInstantiation(Roles.ADMIN)
public class ReactionsPage extends BasePage {
    public static final Logger logger = LoggerFactory.getLogger(ReactionsPage.class);
    public ReactionsPage(PageParameters params) {
        super(params);
        TheApp theApp = TheApp.getTheApp();
        Session session = Session.get(this);
        ArrayList<Reaction> reactions = TheApp.getTheApp().getReactions();
        RepeatingView view = new RepeatingView("reaction");
        add(view);
        for (Reaction reaction : reactions) {
            AbstractItem viewItem = new AbstractItem(view.newChildId());
            Label name = new Label("name", reaction.name);
            name.add(new AttributeModifier("data-id", reaction.id));
            viewItem.add(name);
            viewItem.add(new Label("comment", reaction.comment));
            view.add(viewItem);
        }
        AjaxLink delReaction = new AjaxLink("delReaction") {
            @Override
            public void onClick(AjaxRequestTarget art) {
                StringValue val = getRequest().getRequestParameters().getParameterValue("id");
                String str = val.toString();
                if (!str.isEmpty() && !"0".equals(str)) {
                    delReaction(Integer.parseInt(str));
                    setResponsePage(ReactionsPage.class);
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
        add(delReaction);
        add(new EditForm("form"));
    }
    static class EditForm extends Form {
        public EditForm(String id) {
            super(id);
            HiddenField<Integer> idField = new HiddenField<>("dlgId", Model.of(0));
            TextField<String> nameField = new TextField<>("dlgName", Model.of(""));
            TextField<String> commentField = new TextField<>("dlgComment", Model.of(""));
            add(idField);
            add(nameField);
            add(commentField);
            add(new AjaxSubmitLink("submit") {
                @Override
                protected void onSubmit(AjaxRequestTarget art, Form form) {
                    int id = idField.getModelObject();
                    String name = nameField.getModelObject();
                    String comment = commentField.getModelObject();
                    if (name == null || name.trim().isEmpty()) {
                        art.appendJavaScript("alert('Необходимо указать имя');");
                        return;
                    }
                    if(id == 0) {
                        if(!TheApp.getTheApp().addReaction(new Reaction(id, name, comment))) {
                            art.appendJavaScript("alert('Не удалось добавить реакцию');");
                            return;
                        }
                    } else {
                        if(!TheApp.getTheApp().updateReaction(new Reaction(id, name, comment))) {
                            art.appendJavaScript("alert('Не удалось изменить реакцию');");
                            return;
                        }
                    }
                    setResponsePage(ReactionsPage.class);
                }
            });
        }
    }
    void delReaction(int id) {
        TheApp.getTheApp().delReaction(id);
    }
}
