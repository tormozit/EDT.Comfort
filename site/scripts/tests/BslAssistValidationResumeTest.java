import java.lang.reflect.AccessibleObject;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.ISchedulingRule;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.emf.common.util.URI;
import org.eclipse.jface.text.DocumentEvent;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.IRegion;
import org.eclipse.jface.text.Region;
import org.eclipse.xtext.resource.XtextResource;
import org.eclipse.xtext.ui.editor.model.DocumentTokenSource;
import org.eclipse.xtext.ui.editor.model.IXtextDocument;
import org.eclipse.xtext.ui.editor.model.XtextDocument;
import org.eclipse.xtext.util.CancelIndicator;

/** Успешная проверка от сторожа погашает запрос на возобновление после автодополнения. */
public final class BslAssistValidationResumeTest
{
    public static void main(String[] args) throws Exception
    {
        verify("сторож уже проверил текущий текст", true, false, false, 0);
        verify("отменённую проверку никто не заменил", false, false, false, 1);
        verify("после успеха появилась новая правка", true, true, false, 1);
        verify("после успеха обновлены типы вызывающих методов", true, false, true, 1);
        verifyRecoveryDuringAssist("сторож проверки", "runValidationGuard");
        verifyRecoveryDuringAssist("окончание синхронизации", "restartMissedValidations");
        verifyRecoveryDuringAssist("чтение для подсказки", "restartValidationAfterAssistRead");
    }

    private static void verify(String name, boolean completed, boolean newEdit, boolean callerTypes, int expected)
        throws Exception
    {
        Class<?> reloader = Class.forName("tormozit.ContentAssistSessionReloader");
        Class<?> assist = Class.forName(reloader.getName() + "$AssistPriority");
        var doc = new TestDocument();
        Job validation = Job.create("Test validation", monitor -> Status.OK_STATUS);
        doc.setValidationJob(validation);
        validation.schedule(60_000);
        var priority = (AutoCloseable)accessible(assist.getDeclaredMethod("begin", IDocument.class)).invoke(null, doc);
        Job resume = (Job)accessible(assist.getDeclaredField("resume")).get(priority);
        var rule = new ISchedulingRule()
        {
            @Override public boolean contains(ISchedulingRule other) { return this == other; }
            @Override public boolean isConflicting(ISchedulingRule other) { return this == other; }
        };
        resume.setRule(rule);
        Job.getJobManager().beginRule(rule, null);
        try
        {
            priority.close();
            if (validation.getState() != Job.NONE)
                throw new AssertionError("Автодополнение должно отменить ожидающую проверку");
            var changed = accessible(reloader.getDeclaredMethod("noteDocumentChangedForValidation", DocumentEvent.class));
            changed.invoke(null, new DocumentEvent(doc, 0, 0, "x"));
            if (completed)
            {
                var finished = new CountDownLatch(1);
                validation.addJobChangeListener(new JobChangeAdapter()
                {
                    @Override public void done(IJobChangeEvent event) { finished.countDown(); }
                });
                validation.schedule();
                if (!finished.await(5, TimeUnit.SECONDS))
                    throw new AssertionError("Проверка от сторожа не завершилась");
            }
            if (newEdit)
            {
                doc.stamp++;
                changed.invoke(null, new DocumentEvent(doc, 0, 0, "y"));
            }
            if (callerTypes)
                accessible(reloader.getDeclaredMethod("deferredCallerTypesReady", IXtextDocument.class)).invoke(null, doc);
            accessible(assist.getDeclaredMethod("resumeValidation")).invoke(priority);
            if (doc.restarts != expected)
                throw new AssertionError(name + ". Ожидалось запусков " + expected + ", получено " + doc.restarts);
            System.out.println("PASS " + name);
        }
        finally
        {
            resume.cancel();
            validation.cancel();
            Job.getJobManager().endRule(rule);
        }
    }

    private static void verifyRecoveryDuringAssist(String name, String recoveryMethod) throws Exception
    {
        Class<?> reloader = Class.forName("tormozit.ContentAssistSessionReloader");
        Class<?> assist = Class.forName(reloader.getName() + "$AssistPriority");
        var doc = new TestDocument();
        doc.setValidationJob(Job.create("Test validation", monitor -> Status.OK_STATUS));
        accessible(reloader.getDeclaredMethod("noteDocumentChangedForValidation", DocumentEvent.class))
            .invoke(null, new DocumentEvent(doc, 0, 0, "x"));
        var watches = (Map<?, ?>)accessible(reloader.getDeclaredField("VALIDATION_WATCHES")).get(null);
        var priority = (AutoCloseable)accessible(assist.getDeclaredMethod("begin", IDocument.class)).invoke(null, doc);
        Job resume = (Job)accessible(assist.getDeclaredField("resume")).get(priority);
        try (priority)
        {
            if ("runValidationGuard".equals(recoveryMethod))
            {
                Object watch = watches.get(doc);
                accessible(reloader.getDeclaredMethod(recoveryMethod, watch.getClass())).invoke(null, watch);
            }
            else if ("restartValidationAfterAssistRead".equals(recoveryMethod))
                accessible(reloader.getDeclaredMethod(recoveryMethod, IDocument.class, long.class, boolean.class))
                    .invoke(null, doc, doc.stamp, true);
            else
                accessible(reloader.getDeclaredMethod(recoveryMethod)).invoke(null);
            if (doc.restarts != 0)
                throw new AssertionError(name + " запустил проверку при активном автодополнении");
        }
        finally
        {
            resume.cancel();
            watches.remove(doc);
        }
        accessible(assist.getDeclaredMethod("resumeValidation")).invoke(priority);
        if (doc.restarts != 1)
            throw new AssertionError(name + " не восстановил проверку после автодополнения");
        System.out.println("PASS " + name + " ждёт завершения автодополнения");
    }

    private static <T extends AccessibleObject> T accessible(T member)
    {
        member.setAccessible(true);
        return member;
    }

    private static final class TestDocument extends XtextDocument
    {
        long stamp = 1;
        int restarts;

        TestDocument()
        {
            super(new DocumentTokenSource()
            {
                @Override protected IRegion computeDamageRegion(DocumentEvent event) { return new Region(0, 0); }
            }, null);
            setInput(new XtextResource(URI.createURI("platform:/resource/Test/Module.bsl")));
        }

        @Override public long getModificationStamp() { return stamp; }
        @Override public CancelIndicator getCancelIndicator() { return CancelIndicator.NullImpl; }
        @Override public void checkAndUpdateAnnotations() { restarts++; }
    }
}




