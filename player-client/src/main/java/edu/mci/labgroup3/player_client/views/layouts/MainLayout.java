package edu.mci.labgroup3.player_client.views.layouts;

import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;
import edu.mci.labgroup3.player_client.views.ServerListView;

@Layout
public class MainLayout extends AppLayout {

    public MainLayout() {
        addToNavbar(new DrawerToggle(), new H1(getTranslation("app.title")));
        addToDrawer(configureSideNav());
    }

    private SideNav configureSideNav() {
        SideNav sideNav = new SideNav();
        sideNav.addItem(new SideNavItem(getTranslation("side-nav.join-server"), ServerListView.class, VaadinIcon.SERVER.create()));
        sideNav.addItem(new SideNavItem(getTranslation("side-nav.settings"), ServerListView.class, VaadinIcon.COG.create()));
        return sideNav;
    }
}
