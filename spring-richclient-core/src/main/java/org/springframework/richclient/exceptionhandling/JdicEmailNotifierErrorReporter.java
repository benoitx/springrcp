package org.springframework.richclient.exceptionhandling;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import java.util.ArrayList;

import javax.swing.JOptionPane;

import org.apache.commons.lang.StringUtils;
import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.jdesktop.swingx.error.ErrorInfo;
import org.jdesktop.swingx.error.ErrorReporter;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.support.MessageSourceAccessor;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.richclient.application.ApplicationServicesLocator;

/**
 * <p>
 * This email reporter can be added as {@link ErrorReporter} to the
 * {@link JXErrorDialogExceptionHandler}. The email reporter uses the
 * <a href="https://jdic.dev.java.net/">JDIC</a> library to access your mail client. To
 * use and deploy this correctly, you need to have the correct native libraries
 * for your platform and have them added to your VM startup
 * (-Djava.library.path).
 * </p>
 * <p>
 * The following libs are needed:
 * </p>
 * <ul>
 * <li><em>jdic-shared</em>: this one is always needed, shared across
 * platforms.</li>
 * <li><em>jdic-stub-{linux/windows}</em>: platform specific java classes.</li>
 * <li><em>jdic-native-{linux/windows}</em>: platform specific native
 * libraries.</li>
 * </ul>
 * <p>
 * During development, maven can add the correct jars to your classpath by using
 * a profile that is os specific (see pom.xml of spring-richclient-jdk5). Note
 * that you still have to add the native libraries to your environment. You can
 * do this by unpacking the jdic-native-* file and setting the
 * -Djava.library.path to that directory.
 * </p>
 * <p>
 * In production the same setup should be used. A webstart app should use os
 * specific and native dependencies to have the correct jars downloaded and the
 * native library unpacked and added to the environment.
 * </p>
 *
 * @author Jan Hoskens
 * @author Geoffrey De Smet
 */
public class JdicEmailNotifierErrorReporter implements ErrorReporter, BeanNameAware, InitializingBean {

    private MessageSourceAccessor messageSourceAccessor;

    private boolean outlookWorkaroundEnabled = true;
    
    private String id = null;

    public void setOutlookWorkaroundEnabled(boolean outlookWorkaroundEnabled) {
        this.outlookWorkaroundEnabled = outlookWorkaroundEnabled;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setBeanName(String beanName) {
        if (getId() == null) {
            setId(beanName);
        }
    }

    public void afterPropertiesSet() {
        if (messageSourceAccessor == null) {
            messageSourceAccessor = (MessageSourceAccessor) ApplicationServicesLocator.services().getService(
                    MessageSourceAccessor.class);
        }
    }

    public void reportError(ErrorInfo info) {
        String mailTo = getMessageByKeySuffix(".mailTo");
        if (StringUtils.isEmpty(mailTo)) {
            return;
        }

        Throwable errorException = info.getErrorException();
        Object[] messageParams;
        if (errorException != null) {
            messageParams = new Object[] {
                errorException,
                getStackTraceString(errorException)
            };
        } else {
            messageParams = new Object[] {
                info.getBasicErrorMessage(),
                info.getDetailedErrorMessage()
            };
        }

        String subject = getMessageByKeySuffix(".subject", messageParams);
        String body = getMessageByKeySuffix(".body", messageParams);

        try {
            String uriString = String.format("mailto:%s?subject=%s&body=%s",
                    mailTo,
                    URLEncoder.encode(subject, StandardCharsets.UTF_8.name()),
                    URLEncoder.encode(body, StandardCharsets.UTF_8.name()));
            Desktop.getDesktop().mail(new URI(uriString));
        } catch (IOException | URISyntaxException e) {
            String message = getMessageByKeySuffix(".mailException");
            throw new IllegalStateException(message, e);
        } catch (UnsupportedOperationException e) {
            String message = getMessageByKeySuffix(".noDefaultMailClient");
            throw new IllegalStateException(message, e);
        }
    }

    protected String getMessageByKeySuffix(String keySuffix) {
        return getMessageByKeySuffix(keySuffix, null);
    }

    protected String getMessageByKeySuffix(String keySuffix, Object[] params) {
        List<String> messageKeyList = new ArrayList<String>();
        if (getId() != null) {
            messageKeyList.add(getId() + keySuffix);
        }
        messageKeyList.add("jdicEmailNotifierErrorReporter" + keySuffix);
        messageKeyList.add("emailNotifierErrorReporter" + keySuffix);
        String[] messagesKeys = messageKeyList.toArray(new String[messageKeyList.size()]);
        return messageSourceAccessor.getMessage(new DefaultMessageSourceResolvable(
                messagesKeys, params, messagesKeys[0]));
    }

    protected String getStackTraceString(Throwable t) {
        StringWriter stringWriter = new StringWriter();
        PrintWriter printWriter = new PrintWriter(stringWriter, true);
        t.printStackTrace(printWriter);
        printWriter.flush();
        stringWriter.flush();
        return stringWriter.toString();
    }

}