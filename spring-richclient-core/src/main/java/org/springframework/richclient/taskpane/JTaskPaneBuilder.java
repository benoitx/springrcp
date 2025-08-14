package org.springframework.richclient.taskpane;

import org.jdesktop.swingx.JXHyperlink;
import org.jdesktop.swingx.JXTaskPane;
import org.jdesktop.swingx.JXTaskPaneContainer;
import org.springframework.richclient.application.ApplicationServicesLocator;
import org.springframework.richclient.command.AbstractCommand;
import org.springframework.richclient.command.CommandGroup;
import org.springframework.richclient.command.CommandGroupJComponentBuilder;
import org.springframework.richclient.image.IconSource;

import javax.swing.*;
import java.awt.*;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

public class JTaskPaneBuilder extends CommandGroupJComponentBuilder
{
    private IconSource iconSource = null;

    private boolean onlyOneExpanded = true;
    private JTaskPaneCommandButtonConfigurer configurer = new JTaskPaneCommandButtonConfigurer();

    private IconGenerator<AbstractCommand> iconGenerator;

    protected JComponent buildRootComponent(AbstractCommand command)
    {
        JXTaskPaneContainer pane = new JXTaskPaneContainer();
        pane.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        pane.setOpaque(false);
        return pane;
    }

    protected JComponent buildChildComponent(JComponent parentComponent, AbstractCommand command, int level)
    {
        if (command != null)
        {
            JXHyperlink button = new JXHyperlink();
            command.attach(button, configurer);
            parentComponent.add(button);
            return button;
        }
        return null;
    }

    public boolean hasOnlyOneExpanded()
    {
        return onlyOneExpanded;
    }

    public void setOnlyOneExpanded(boolean onlyOneExpanded)
    {
        this.onlyOneExpanded = onlyOneExpanded;
    }

    protected JComponent buildGroupComponent(JComponent parentComponent, CommandGroup command, int level)
    {
        if (level == 0)
            return parentComponent;

        if (iconSource == null)
            iconSource = (IconSource) ApplicationServicesLocator.services().getService(IconSource.class);
        Icon icon;
        if(command.getIcon() == null && iconGenerator != null)
        {
            icon = iconGenerator.generateIcon(command);
        }
        else
        {
            icon = command.getIcon();
        }

        if (parentComponent instanceof JXTaskPane)
        {
            // Not supported nesting of taskpanes
            return parentComponent;
        }
        else
        {
            final JXTaskPaneContainer parent = (JXTaskPaneContainer) parentComponent;
            final JXTaskPane group = new JXTaskPane();
            group.setTitle(command.getText());
            group.setIcon(icon);
            group.setCollapsed(true);

            if (hasOnlyOneExpanded())
            {
                group.addPropertyChangeListener("collapsed", new PropertyChangeListener()
                {
                    public void propertyChange(PropertyChangeEvent evt)
                    {
                        if (evt.getNewValue() == Boolean.FALSE)
                        {
                            for (Component comp : parent.getComponents())
                            {
                                if (comp instanceof JXTaskPane && comp != group)
                                {
                                    ((JXTaskPane) comp).setCollapsed(true);
                                }
                            }
                        }
                    }
                });
            }

            parent.add(group);

            return group;
        }
    }

    public IconGenerator<AbstractCommand> getIconGenerator()
    {
        return iconGenerator;
    }

    public void setIconGenerator(IconGenerator<AbstractCommand> iconGenerator)
    {
        this.iconGenerator = iconGenerator;
    }
}
