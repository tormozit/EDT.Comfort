package tormozit;

import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.swt.widgets.Shell;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.eclipse.compare.CompareConfiguration;
import org.eclipse.compare.CompareEditorInput;
import org.eclipse.compare.CompareUI;
import org.eclipse.compare.CompareViewerPane;
import org.eclipse.compare.IEditableContent;
import org.eclipse.compare.IEncodedStreamContentAccessor;
import org.eclipse.compare.IModificationDate;
import org.eclipse.compare.contentmergeviewer.TextMergeViewer;
import org.eclipse.compare.internal.CompareUIPlugin;
import org.eclipse.compare.internal.ViewerDescriptor;
import org.eclipse.compare.IStreamContentAccessor;
import org.eclipse.compare.ITypedElement;
import org.eclipse.compare.structuremergeviewer.Differencer;
import org.eclipse.compare.structuremergeviewer.DiffNode;
import org.eclipse.compare.structuremergeviewer.ICompareInput;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IToolBarManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IWorkbenchPage;

/**
 * Общая логика команды «Вставить со сравнением» для handler и контекстного меню.
 */
public final class PasteWithCompareActions
{
    public static final String MENU_LABEL = "Вставить со сравнением"; //$NON-NLS-1$

    private PasteWithCompareActions()
    {
    }

    public static void run(Shell shell, IWorkbenchPart part, IEditorPart editorPart)
    {
        run(shell, TextEditor.resolveContext(part, editorPart));
    }

    public static void run(Shell shell, TextEditor.Context ctx)
    {
        if (ctx == null)
        {
            ToastNotification.show(MENU_LABEL,
                "Откройте текстовый редактор с фокусом в поле текста.", 4000);
            return;
        }

        if (!ctx.editable)
        {
            ToastNotification.show(MENU_LABEL,
                "Редактор доступен только для чтения.", 4000);
            return;
        }

        String clipboardText = TextEditor.readClipboardText(shell);
        if (clipboardText == null || clipboardText.isEmpty())
        {
            ToastNotification.show(MENU_LABEL,
                "Буфер обмена пуст или не содержит текста.", 4000);
            return;
        }

        runWithNewText(shell, ctx, clipboardText);
    }

    /**
     * Модальное сравнение выделения с заданным новым текстом (не с буфером обмена).
     *
     * @return {@code true}, если сравнение показано (вставка или отмена), {@code false} если
     *         контекст непригоден или диалог не открылся
     */
    public static boolean runWithNewText(Shell shell, TextEditor.Context ctx, String newText)
    {
        return compareAndInsert(ctx, newText) != null;
    }

    /**
     * Как {@link #runWithNewText}, но сообщает, одобрена ли вставка (окно «Вложенный текст»
     * закрывается только после неё).
     *
     * @return {@code true} — вставка выполнена; {@code false} — отмена или сравнение не открылось
     */
    public static boolean runWithNewTextInserted(Shell shell, TextEditor.Context ctx, String newText)
    {
        return Boolean.TRUE.equals(compareAndInsert(ctx, newText));
    }

    /** @return вставка выполнена / отменена; {@code null} — контекст непригоден или диалог не открылся */
    private static Boolean compareAndInsert(TextEditor.Context ctx, String newText)
    {
        if (ctx == null || !ctx.editable)
            return null;

        try
        {
            StringFragmentCompareInput input = new StringFragmentCompareInput(
                ctx.selectedText,
                newText != null ? newText : "", //$NON-NLS-1$
                ctx.compareViewerType,
                ctx);

            String result = input.openDialog();
            if (result == null)
                return Boolean.FALSE;

            TextEditor.replaceSelectionAndSelect(ctx, result);
            return Boolean.TRUE;
        }
        catch (Exception e)
        {
            Global.log("PasteWithCompareActions.runWithNewText: " + e); //$NON-NLS-1$
            ToastNotification.show(MENU_LABEL,
                "Не удалось открыть сравнение: " + e.getMessage(), 5000);
            return null;
        }
    }

    public static boolean isAvailable(Shell shell, IWorkbenchPart part, IEditorPart editorPart)
    {
        return isAvailable(shell, TextEditor.resolveContext(part, editorPart));
    }

    public static boolean isAvailable(Shell shell, TextEditor.Context ctx)
    {
        return ctx != null
            && ctx.editable
            && TextEditor.clipboardHasText(shell);
    }

    /**
     * Модальное сравнение двух строковых фрагментов с редактируемой правой панелью.
     */
    private static final class StringFragmentCompareInput extends CompareEditorInput
    {
        private static final String OK_LABEL = "Вставить"; //$NON-NLS-1$
        /** id из {@code plugin.xml} бандла {@code com._1c.g5.v8.dt.bsl.ui}. */
        private static final String BSL_XTEXT_VIEWER_ID =
            "com._1c.g5.v8.dt.bsl.Bsl.compare.contentMergeViewers"; //$NON-NLS-1$

        private final String compareViewerType;
        private final EditableStringCompareElement leftElement;
        private final EditableStringCompareElement rightElement;
        /** Контекст вызывающего редактора — левая панель сравнения всегда его фрагмент (см. {@link #showInModule}). */
        private final TextEditor.Context ctx;
        /** Устанавливается только при нажатии OK в диалоге (не опрашивать {@link #okPressed()} вручную). */
        private boolean insertConfirmed;

        /** Панель «Текущая строка» под панелями сравнения — {@code null} до {@link #createContents}. */
        private CompareCurrentLinesPanel currentLinesPanel;
        /** {@code StyledText} панелей сравнения текущего {@link TextMergeViewer} (для отслеживания каретки). */
        private StyledText leftEditorText;
        private StyledText rightEditorText;
        /** Для разовой активации подсветки текущей строки — см. {@code StructureToggleController.setSourceViewers}. */
        private org.eclipse.jface.text.source.SourceViewer leftSourceViewer;
        private org.eclipse.jface.text.source.SourceViewer rightSourceViewer;
        /** Пункт «Сравнить ИР» в тулбаре добавляется один раз (см. {@link #addCompareInIrToolbarActionOnce}). */
        private boolean toolbarActionAdded;
        /**
         * Последний вьюер, для которого навешены наши кнопки и панель «Текущая строка». Смена
         * режима сравнения в выпадающем списке пересоздаёт вьюер вместе с тулбаром (наши кнопки
         * при этом пропадают) — при новом экземпляре навешиваем всё заново.
         */
        private Viewer lastHookedViewer;
        /**
         * Предпочтительный просмотрщик BSL применяется только при первом создании вьюера.
         * Иначе {@link #applyPreferredBslViewerDescriptor} на каждый {@code findContentViewer}
         * перетирал бы выбор пользователя из выпадающего списка режимов сравнения (и
         * {@code CompareContentViewerSwitchingPane} возвращал бы тот же экземпляр вьюера
         * без пересчёта различий — issue 406).
         */
        private boolean preferredBslDescriptorApplied;

        StringFragmentCompareInput(String leftText, String rightText, String compareViewerType,
            TextEditor.Context ctx)
        {
            super(createConfiguration());
            this.compareViewerType = compareViewerType != null && !compareViewerType.isBlank()
                ? compareViewerType
                : "txt"; //$NON-NLS-1$
            this.ctx = ctx;
            leftElement = new EditableStringCompareElement(
                "selection." + this.compareViewerType, leftText, this.compareViewerType, false); //$NON-NLS-1$
            rightElement = new EditableStringCompareElement(
                "clipboard." + this.compareViewerType, rightText, this.compareViewerType, true); //$NON-NLS-1$
        }

        /**
         * Под панелями сравнения — на всю ширину окна панель «Текущая строка»
         * с содержимым строки под кареткой слева и справа.
         */
        @Override
        public Control createContents(Composite parent)
        {
            /*
             * parent — композит из org.eclipse.compare.internal.CompareDialog.createDialogArea
             * (стандартный Dialog.createDialogArea со штатными отступами JFace в DLU) — в нём же
             * рядом с нашим container лежит статусная строка диалога («Слева: X:Y, Справа: X:Y,
             * входящее изменение #N» — CompareContainer.setStatusMessage). Уменьшаем отступы
             * этого композита напрямую, без обращения к самому CompareDialog (internal-класс,
             * создаётся не нами — через CompareUI.openCompareDialog).
             */
            if (parent.getLayout() instanceof GridLayout parentLayout)
            {
                parentLayout.marginHeight = 2;
                parentLayout.verticalSpacing = 2;
            }
            Composite container = new Composite(parent, SWT.NONE);
            GridLayout containerLayout = new GridLayout(1, false);
            containerLayout.marginWidth = 0;
            containerLayout.marginHeight = 0;
            container.setLayout(containerLayout);

            /*
             * Подписи — из тех же CompareConfiguration.leftLabel/rightLabel, что показаны
             * заголовками над панелями сравнения выше (единый источник, без дублирования строк).
             */
            currentLinesPanel = CompareCurrentLinesPanel.create(container,
                getCompareConfiguration().getLeftLabel(null),
                getCompareConfiguration().getRightLabel(null));
            currentLinesPanel.setCompareInIrSupplier(this::supplyFullTextsForIr);
            Composite currentLinesComposite = currentLinesPanel.getControl();

            Control comparePane = super.createContents(container);
            comparePane.moveAbove(currentLinesComposite);

            comparePane.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
            currentLinesComposite.setLayoutData(new GridData(SWT.FILL, SWT.BEGINNING, true, false));

            // super.createContents уже закончил создание вьюера и установил pane.content.
            Object paneObj = Global.getField(this, "fContentInputPane"); //$NON-NLS-1$
            if (paneObj instanceof CompareViewerPane pane && !pane.isDisposed())
            {
                IToolBarManager manager = CompareViewerPane.getToolBarManager(pane);
                if (manager != null)
                    installStructureToggle(pane, manager);
            }
            return container;
        }

        /**
         * Выбор просмотрщика — в момент создания viewer по реальному {@link ICompareInput}:
         * {@code CompareContentViewerSwitchingPane} принимает только дескриптор из списка,
         * найденного для этого input (иначе остаётся «Сравнение по умолчанию»).
         */
        @Override
        public Viewer findContentViewer(Viewer oldViewer, ICompareInput input, Composite parent)
        {
            applyPreferredBslViewerDescriptor(oldViewer, input);
            Viewer viewer = super.findContentViewer(oldViewer, input, parent);
            CompareViewerTitle.localizeViewerData(viewer);
            hookCurrentLineTracking(viewer);
            return viewer;
        }

        /**
         * Работает только для штатного {@link TextMergeViewer} (обычное/Xtext сравнение):
         * доступ к его панелям — через приватные поля {@code fLeft}/{@code fRight}
         * (недокументированный внутренний API Eclipse Compare, публичного способа нет).
         * Для семантического просмотрщика BSL (GumTree) панель просто остаётся пустой.
         */
        private void hookCurrentLineTracking(Viewer viewer)
        {
            if (currentLinesPanel == null)
                return;

            if (!(viewer instanceof TextMergeViewer mergeViewer))
            {
                leftEditorText = null;
                rightEditorText = null;
                currentLinesPanel.renderPlain(0, ""); //$NON-NLS-1$
                currentLinesPanel.renderPlain(1, ""); //$NON-NLS-1$
                return;
            }

            /*
             * Новый экземпляр вьюера (первое открытие или смена режима сравнения) — тулбар
             * пересобран штатным механизмом, наши кнопки и «Структуру» навешиваем заново.
             */
            if (viewer != lastHookedViewer)
            {
                lastHookedViewer = viewer;
                toolbarActionAdded = false;
            }

            leftEditorText = MergeViewerReflection.extractStyledText(mergeViewer, "fLeft"); //$NON-NLS-1$
            rightEditorText = MergeViewerReflection.extractStyledText(mergeViewer, "fRight"); //$NON-NLS-1$
            leftSourceViewer = MergeViewerReflection.extractSourceViewer(mergeViewer, "fLeft"); //$NON-NLS-1$
            rightSourceViewer = MergeViewerReflection.extractSourceViewer(mergeViewer, "fRight"); //$NON-NLS-1$
            CompareConfiguration config = getCompareConfiguration();
            String semanticLeft = config != null ? config.getLeftLabel(null) : null;
            String semanticRight = config != null ? config.getRightLabel(null) : null;
            TwoSideCurrentLinesSync.hook(currentLinesPanel, leftEditorText, rightEditorText,
                mergeViewer, config, semanticLeft, semanticRight);
            addCompareInIrToolbarActionOnce();
            if (rightEditorText != null && rightEditorText.getEditable())
                TextMergeEditorHook.installEditorKeys(rightEditorText, rightSourceViewer);
        }

        /**
         * Добавляет «Сравнить ИР» в левый край верхней командной панели просмотрщика
         * сравнения — тот же {@link IToolBarManager}, что уже содержит штатные кнопки
         * навигации по различиям ({@code CompareViewerPane.getToolBarManager}), а не в
         * свою панель снизу. {@code fContentInputPane} — приватное поле
         * {@link CompareEditorInput}, доступно через reflection и в подклассе.
         *
         * <p>{@code IToolBarManager} не даёт прямого «добавить в начало» без ID
         * существующего элемента — пересобираем список: наш пункт первым, затем то,
         * что уже было.
         *
         * @return {@code true}, если пункт добавлен (панель тулбара уже готова)
         */
        private boolean addCompareInIrToolbarAction()
        {
            Object paneObj = Global.getField(this, "fContentInputPane"); //$NON-NLS-1$
            if (!(paneObj instanceof CompareViewerPane pane) || pane.isDisposed())
                return false;
            IToolBarManager toolBarManager = CompareViewerPane.getToolBarManager(pane);
            if (toolBarManager == null)
                return false;

            IContributionItem[] existingItems = toolBarManager.getItems();
            toolBarManager.removeAll();

            /*
             * НЕ placeToggleButtonAtViewFormTopLeft (как в 3-way) — CompareViewerPane.setText()
             * декомпилирован: делает getTopLeft() и БЕЗУСЛОВНЫЙ checkcast на CLabel (см.
             * .tmp/bundles/ecompare/CompareViewerPane.javap-c.txt). Если topLeft подменить своей
             * обёрткой, любой последующий вызов pane.setText(...)/setImage(...) (заголовок
             * обновляется при смене входа) кидает ClassCastException — что и снесло штатный
             * тулбар при реальном тесте (см. CompareEditorCurrentLinesHook). Первым в toolBarManager —
             * компромисс (дальше от заголовка, зато не ломает pane).
             */
            installStructureToggleLater(pane, toolBarManager);

            Action compareInIrAction = new Action(IrCompareValuesHandler.MENU_LABEL)
            {
                @Override
                public void run()
                {
                    currentLinesPanel.triggerCompareInIr();
                }
            };
            compareInIrAction.setToolTipText(IrCompareValuesHandler.TOOLTIP + Global.pluginSignForTooltip());
            toolBarManager.add(compareInIrAction);
            Action showInModuleAction = new Action(ShowInModuleHandler.MENU_LABEL)
            {
                @Override
                public void run()
                {
                    showInModule();
                }
            };
            ImageDescriptor showInModuleIcon = ShowInModuleHandler.iconDescriptor();
            if (showInModuleIcon != null)
            {
                showInModuleAction.setImageDescriptor(showInModuleIcon);
                showInModuleAction.setText(""); //$NON-NLS-1$
            }
            showInModuleAction.setToolTipText(
                ShowInModuleHandler.MENU_LABEL + " — " + ShowInModuleHandler.TOOLTIP + Global.pluginSignForTooltip()); //$NON-NLS-1$
            toolBarManager.add(showInModuleAction);

            toolBarManager.add(currentLinesPanel.createVisibilityToggleAction());
            CompareWhitespaceSupport.addIgnoreWhitespaceAction(toolBarManager, lastHookedViewer.getControl(), getCompareConfiguration());
            toolBarManager.add(new Separator());
            for (IContributionItem item : existingItems)
                toolBarManager.add(item);

            toolBarManager.update(true);

            /*
             * Кнопка «Показать в модуле» добавлена — с этого момента отслеживаем окно
             * для «Последних мест» (см. CompareRecentPlacesTracker): окно вставки
             * длительно активно → текущий метод модуля вызывающего редактора (левая
             * панель — его фрагмент, той же строкой живёт и сама кнопка). Метод — по
             * каретке фокусной панели; если фокус в правой панели (буфер обмена), её
             * строка мапится в левую.
             */
            CompareRecentPlacesTracker.track(pane.getShell(), () -> {
                if (ctx == null || ctx.editor == null || leftEditorText == null || leftEditorText.isDisposed())
                    return null;
                IFile file = ctx.editor.getEditorInput().getAdapter(IFile.class);
                if (file == null)
                    return null;
                return CompareRecentPlacesTracker.forTwoSides(file, leftEditorText, rightEditorText);
            });
            return true;
        }

        private static final String STRUCTURE_WRAPPED_KEY = "comfort.pasteStructureWrapped"; //$NON-NLS-1$

        /**
         * Панель «Структура» — ПОСЛЕ того, как фреймворк закончит создавать вьюер, а не внутри
         * {@code findContentViewer}. Причина конкретная: репарентинг control'а вьюера
         * ({@code setParent}) и подмена {@code pane.setContent(...)} прямо посреди его создания
         * ломали конструкцию ({@code SWTException: Widget is disposed}), а {@code pane.getContent()}
         * на тот момент ещё не указывал на новый вьюер. Первую установку выполняем после
         * {@code super.createContents}, до показа окна; {@code asyncExec} остаётся для смены вьюера.
         *
         * <p>Кнопку добавляем в тулбар через {@code insert(0, …)} — тулбар к этому моменту уже
         * собран, пересобирать его повторно не нужно.
         */
        private void installStructureToggleLater(CompareViewerPane pane, IToolBarManager toolBarManager)
        {
            if (!"bsl".equalsIgnoreCase(compareViewerType)) //$NON-NLS-1$
                return;
            Display display = pane.getDisplay();
            if (display == null || display.isDisposed())
                return;
            display.asyncExec(() ->
            {
                installStructureToggle(pane, toolBarManager);
            });
        }

        private void installStructureToggle(CompareViewerPane pane, IToolBarManager toolBarManager)
        {
            if (!"bsl".equalsIgnoreCase(compareViewerType)) //$NON-NLS-1$
                return;
            if (pane.isDisposed() || leftEditorText == null || leftEditorText.isDisposed()
                || rightEditorText == null || rightEditorText.isDisposed())
                return;
            Control content = pane.getContent();
            // ViewForm.setContent требует, чтобы control был ПРЯМЫМ ребёнком самого pane.
            if (content == null || content.isDisposed() || content.getParent() != pane)
                return;
            /*
             * Идемпотентность: при смене режима сравнения приходит новый control (маркера нет —
             * оборачиваем), при повторном срабатывании для того же — пропуск, чтобы не
             * наслаивать обёртки и не плодить StructureToggleController.
             */
            if (Boolean.TRUE.equals(content.getData(STRUCTURE_WRAPPED_KEY)))
                return;
            content.setData(STRUCTURE_WRAPPED_KEY, Boolean.TRUE);

            Composite wrapper = new Composite(pane, SWT.NONE);
            wrapper.setData(STRUCTURE_WRAPPED_KEY, Boolean.TRUE);
            GridLayout wrapperLayout = new GridLayout(1, false);
            wrapperLayout.marginWidth = 0;
            wrapperLayout.marginHeight = 0;
            wrapper.setLayout(wrapperLayout);
            content.setParent(wrapper);
            content.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
            pane.setContent(wrapper);
            pane.layout(true, true);

            StructureToggleController structureController = new StructureToggleController(wrapper,
                content, leftEditorText, rightEditorText,
                getCompareConfiguration().getLeftLabel(null), getCompareConfiguration().getRightLabel(null),
                "paste"); //$NON-NLS-1$
            structureController.setSourceViewers(leftSourceViewer, rightSourceViewer);
            structureController.setMirrored(getCompareConfiguration().isMirrored());
            ((ToolBarManager) toolBarManager).insert(0,
                new ActionContributionItem(structureController.createToggleAction()));
            toolBarManager.update(true);
        }

        private void addCompareInIrToolbarActionOnce()
        {
            if (toolbarActionAdded)
                return;
            toolbarActionAdded = addCompareInIrToolbarAction();
        }

        /**
         * «Показать в модуле» — всегда ведёт в левую панель (реальный открытый редактор,
         * {@code ctx.selectedText}), независимо от того, где сейчас каретка: правая панель —
         * это буфер обмена, без файла. «Сохранить» тут не нужно (вставка — не цель перехода) —
         * диалог закрывается без применения (как {@link #cancelPressed()}), затем открывается
         * реальный модуль на строке, соответствующей каретке в левой панели.
         */
        private void showInModule()
        {
            if (ctx == null || ctx.editor == null || leftEditorText == null || leftEditorText.isDisposed())
                return;
            try
            {
                IFile file = ctx.editor.getEditorInput().getAdapter(IFile.class);
                if (file == null)
                {
                    Global.log("PasteWithCompareActions.showInModule: нет реального файла у левого редактора"); //$NON-NLS-1$
                    return;
                }

                int baseLine = ctx.viewer.getDocument().getLineOfOffset(ctx.offset);
                int relativeLine = CompareLineRangeMatcher.lineAtCaret(leftEditorText);
                int line1Based = baseLine + relativeLine + 1;

                IWorkbenchPage page = ctx.editor.getEditorSite().getPage();
                Shell workbenchShell = page.getWorkbenchWindow().getShell();

                Shell dialogShell = leftEditorText.getShell();
                ModalSaveCloseHelper.Choice choice = ModalSaveCloseHelper.confirmClose(dialogShell,
                    "Закрыть окно сравнения и перейти в модуль?"); //$NON-NLS-1$
                if (choice != ModalSaveCloseHelper.Choice.PROCEED)
                    return;

                cancelPressed();
                dialogShell.close();

                ShowInModuleHandler.openBslModule(file, line1Based, page, workbenchShell);
            }
            catch (Exception e)
            {
                ToastNotification.show(ShowInModuleHandler.MENU_LABEL,
                    "Ошибка перехода в модуль: " + e, 6000); //$NON-NLS-1$
            }
        }

        /** Полные тексты обеих сторон (не текущей строки) — для кнопки «Сравнить ИР». */
        private CompareCurrentLinesPanel.FullTextPair supplyFullTextsForIr()
        {
            if (leftEditorText == null || leftEditorText.isDisposed()
                || rightEditorText == null || rightEditorText.isDisposed())
                return null;
            CompareConfiguration config = getCompareConfiguration();
            String leftLabel = config != null ? config.getLeftLabel(null) : null;
            String rightLabel = config != null ? config.getRightLabel(null) : null;
            boolean mirrored = config != null && config.isMirrored();
            String liveLeft = TwoSideCurrentLinesSync.visualSideLabel(leftLabel, rightLabel, mirrored, true);
            String liveRight = TwoSideCurrentLinesSync.visualSideLabel(leftLabel, rightLabel, mirrored, false);
            String title = liveLeft + " / " + liveRight; //$NON-NLS-1$
            IFile editorFile = null;
            if (ctx != null && ctx.editor != null && ctx.editor.getEditorInput() != null)
                editorFile = ctx.editor.getEditorInput().getAdapter(IFile.class);
            return new CompareCurrentLinesPanel.FullTextPair(
                leftEditorText.getText(), rightEditorText.getText(), title, liveLeft, liveRight,
                IrCompareValuesHandler.syntaxVariantFor(compareViewerType),
                CompareLineRangeMatcher.lineAtCaret(leftEditorText),
                CompareLineRangeMatcher.lineAtCaret(rightEditorText),
                editorFile, editorFile);
        }

        /**
         * Для BSL при первом открытии — Xtext («Сравнение встроенного языка»): построчное
         * сравнение с подсветкой синтаксиса. Семантический GumTree-просмотрщик для этой
         * команды не годится — он выравнивает по AST и на слегка разошедшихся текстах
         * помечает изменённым почти весь метод (issue 406). Пользователь при желании
         * переключит режим сам — поэтому применяем ровно один раз.
         */
        private void applyPreferredBslViewerDescriptor(Viewer oldViewer, Object input)
        {
            if (!"bsl".equals(compareViewerType) || preferredBslDescriptorApplied) //$NON-NLS-1$
                return;
            try
            {
                CompareConfiguration config = getCompareConfiguration();
                CompareUIPlugin plugin = CompareUIPlugin.getDefault();
                if (config == null || plugin == null)
                    return;
                ViewerDescriptor[] descriptors = plugin.findContentViewerDescriptor(
                    oldViewer, input, config);
                if (descriptors == null || descriptors.length == 0)
                    return;
                preferredBslDescriptorApplied = true;
                ViewerDescriptor preferred = findViewerDescriptorById(descriptors, BSL_XTEXT_VIEWER_ID);
                if (preferred != null)
                    setContentViewerDescriptor(preferred);
            }
            catch (Exception e)
            {
                Global.log("StringFragmentCompareInput.applyPreferredBslViewerDescriptor: " + e); //$NON-NLS-1$
            }
        }

        private static ViewerDescriptor findViewerDescriptorById(
            ViewerDescriptor[] descriptors, String viewerId)
        {
            for (ViewerDescriptor descriptor : descriptors)
            {
                Object config = Global.getField(descriptor, "fConfiguration"); //$NON-NLS-1$
                if (config == null)
                    continue;
                Object id = Global.invoke(config, "getAttribute", "id"); //$NON-NLS-1$ //$NON-NLS-2$
                if (viewerId.equals(id))
                    return descriptor;
            }
            return null;
        }

        private static CompareConfiguration createConfiguration()
        {
            CompareConfiguration config = new CompareConfiguration();
            config.setLeftEditable(false);
            config.setRightEditable(true);
            config.setLeftLabel("Выделенный текст"); //$NON-NLS-1$
            config.setRightLabel("Новый текст"); //$NON-NLS-1$
            return config;
        }

        /**
         * Открывает модальный диалог сравнения.
         *
         * @return текст правой панели после подтверждения, или {@code null} при отмене
         */
        String openDialog()
        {
            insertConfirmed = false;
            CompareUI.openCompareDialog(this);
            if (!insertConfirmed)
                return null;
            IDocument doc = CompareUI.getDocument(rightElement);
            if (doc != null)
                return doc.get();
            return rightElement.getContent();
        }

        @Override
        protected Object prepareInput(IProgressMonitor monitor)
        {
            return new DiffNode(null, Differencer.CHANGE, null, leftElement, rightElement);
        }

        @Override
        public String getOKButtonLabel()
        {
            return OK_LABEL;
        }

        @Override
        public boolean okPressed()
        {
            insertConfirmed = true;
            return super.okPressed();
        }

        @Override
        public void cancelPressed()
        {
            insertConfirmed = false;
            super.cancelPressed();
        }

        /**
         * Кнопка «Вставить» доступна сразу: подтверждение не привязано к «грязности» правой панели.
         */
        @Override
        public boolean isSaveNeeded()
        {
            return true;
        }

        /**
         * Строковый элемент для модального сравнения через Eclipse Compare API.
         * {@link #getType()} возвращает расширение файла (например {@code bsl}) для выбора merge-viewer.
         */
        private static final class EditableStringCompareElement
            implements ITypedElement, IStreamContentAccessor, IEncodedStreamContentAccessor,
                IEditableContent, IModificationDate
        {
            private static final long MODIFICATION_DATE = System.currentTimeMillis();

            private String content;
            private final String name;
            private final String compareViewerType;
            private final boolean editable;

            EditableStringCompareElement(String name, String content, String compareViewerType, boolean editable)
            {
                this.name = name;
                this.content = content != null ? content : ""; //$NON-NLS-1$
                this.compareViewerType = compareViewerType;
                this.editable = editable;
            }

            String getContent()
            {
                return content;
            }

            @Override
            public String getName()
            {
                return name;
            }

            @Override
            public Image getImage()
            {
                return null;
            }

            @Override
            public String getType()
            {
                return compareViewerType;
            }

            @Override
            public InputStream getContents()
            {
                return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
            }

            @Override
            public String getCharset()
            {
                return StandardCharsets.UTF_8.name();
            }

            @Override
            public long getModificationDate()
            {
                return MODIFICATION_DATE;
            }

            @Override
            public boolean isEditable()
            {
                return editable;
            }

            @Override
            public void setContent(byte[] newContent)
            {
                if (!editable)
                    return;
                content = newContent != null
                    ? new String(newContent, StandardCharsets.UTF_8)
                    : ""; //$NON-NLS-1$
            }

            @Override
            public ITypedElement replace(ITypedElement dest, ITypedElement src)
            {
                if (!(dest instanceof EditableStringCompareElement destElem))
                    return dest;
                if (src == null)
                    return dest;
                if (src instanceof EditableStringCompareElement srcElem)
                    destElem.content = srcElem.content;
                else if (src instanceof IStreamContentAccessor accessor)
                {
                    try (InputStream in = accessor.getContents())
                    {
                        if (in != null)
                            destElem.content = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                    }
                    catch (IOException | CoreException e)
                    {
                        Global.log("EditableStringCompareElement.replace: " + e.getMessage()); //$NON-NLS-1$
                    }
                }
                return dest;
            }
        }

    }

}
