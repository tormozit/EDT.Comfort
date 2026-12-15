package tormozit;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import com._1c.g5.v8.dt.bsl.model.BinaryExpression;
import com._1c.g5.v8.dt.bsl.model.BinaryOperation;
import com._1c.g5.v8.dt.bsl.model.BslContextDefMethod;
import com._1c.g5.v8.dt.bsl.resource.TypesComputer;
import com._1c.g5.v8.dt.bsl.util.BslUtil;
import com._1c.g5.v8.dt.mcore.DerivedProperty;
import com._1c.g5.v8.dt.mcore.McoreFactory;
import com._1c.g5.v8.dt.mcore.McorePackage;
import com._1c.g5.v8.dt.mcore.Property;
import com._1c.g5.v8.dt.mcore.Type;
import com._1c.g5.v8.dt.mcore.TypeContainer;
import com._1c.g5.v8.dt.mcore.TypeItem;
import com._1c.g5.v8.dt.mcore.util.Environments;
import com._1c.g5.v8.dt.mcore.util.McoreUtil;
import com._1c.g5.v8.dt.platform.IEObjectProvider;
import com._1c.g5.v8.dt.platform.version.IRuntimeVersionSupport;
import com._1c.g5.v8.dt.platform.version.Version;

/** Доработки TypesComputer из EDT bsl 28.0.1.v202605050943; общий адаптер возвратов также для свойств формы. */
final class BslTypesComputerHook
{
    private static final String TARGET = "com._1c.g5.v8.dt.bsl.resource.TypesComputer"; //$NON-NLS-1$
    private static final String CALLBACK = "tormozit.expression.plusTypes"; //$NON-NLS-1$
    /** Только журнал. Результат {@code _compute(Method)} не подменяется. */
    private static final String EXPORT_CALLBACK = "tormozit.export.methodTypes"; //$NON-NLS-1$
    private static final String DESCRIPTOR =
        "(Lcom/_1c/g5/v8/dt/bsl/model/BinaryExpression;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;"; //$NON-NLS-1$
    private static final String EXPORT_DESCRIPTOR =
        "(Lcom/_1c/g5/v8/dt/mcore/Method;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;"; //$NON-NLS-1$
    private static final AtomicBoolean installed = new AtomicBoolean();
    private static final ThreadLocal<Boolean> EXPORT_REENTRY = new ThreadLocal<>();
    /** Повтор той же строки по тому же методу не пишется: иначе буфер растёт на каждом вызове. */
    private static final Set<String> LOGGED_EXPORTS = ConcurrentHashMap.newKeySet();

    private BslTypesComputerHook() {}

    static void install()
    {
        if (!installed.compareAndSet(false, true))
            return;
        BslInvocationTypeRules.installTabularUnload();
        System.getProperties().put(CALLBACK, (Function<Object[], Object>) BslTypesComputerHook::afterBinaryTypes);
        System.getProperties().put(EXPORT_CALLBACK, (Function<Object[], Object>) BslTypesComputerHook::logExportTables);
        if (Boolean.TRUE.equals(System.getProperties().get("tormozit.typeComputation.early"))) //$NON-NLS-1$
        {
            return;
        }
        boolean ok = BslDocCommentDescriptionFix.registerExtraTransformer(new ComputerTransformer(), TARGET);
        if (!ok)
            installed.set(false);
    }

    /**
     * Состав таблиц значений в возврате экспортного метода. Несколько таблиц одного свойства
     * схлопываются в одну: колонки складываются.
     */
    private static Object logExportTables(Object[] args)
    {
        if (!(args[0] instanceof List<?> indexed) || !(args[1] instanceof BslContextDefMethod exported)
            || Boolean.TRUE.equals(EXPORT_REENTRY.get()))
            return args[0];
        EXPORT_REENTRY.set(Boolean.TRUE);
        try
        {
            String merged = mergeSiblingValueTables(indexed, exported);
            if (merged != null && LOGGED_EXPORTS.add((exported.getSourceUri() == null ? "" : exported.getSourceUri()) //$NON-NLS-1$
                + "|merge|" + merged)) //$NON-NLS-1$
                Global.tempLog("export-columns", exported.getName() + " merge " + merged); //$NON-NLS-1$ //$NON-NLS-2$
            String columns = tableColumns(indexed, exported);
            if (columns != null)
            {
                int tables = 1;
                for (int index = 0; index < columns.length() - 2; index++)
                    if (columns.charAt(index) == ' ' && columns.charAt(index + 1) == '|' && columns.charAt(index + 2) == ' ')
                        tables++;
                String line = exported.getName() + " n=" + tables + " [" + columns + "]"; //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                URI source = exported.getSourceUri();
                if (LOGGED_EXPORTS.add((source == null ? "" : source.toString()) + "|" + line)) //$NON-NLS-1$ //$NON-NLS-2$
                    Global.tempLog("export-columns", line); //$NON-NLS-1$
            }
            return args[0];
        }
        catch (RuntimeException error)
        {
            Global.tempLog("export-columns", exported.getName() + " " + error); //$NON-NLS-1$ //$NON-NLS-2$
            return args[0];
        }
        finally
        {
            EXPORT_REENTRY.remove();
        }
    }

    /**
     * Таблицы значений одного свойства (и одноимённые свойства альтернативных структур) становятся одной.
     * {@code null} — схлопывать было нечего. Живую модель с ресурсом не меняет.
     */
    private static String mergeSiblingValueTables(Iterable<?> types, EObject context)
    {
        StringBuilder merged = new StringBuilder();
        mergeLevel(types, context, Collections.newSetFromMap(new IdentityHashMap<>()), merged, 0);
        return merged.length() == 0 ? null : merged.toString();
    }

    private static void mergeLevel(Iterable<?> types, EObject context, Set<EObject> seen, StringBuilder merged, int depth)
    {
        if (types == null || depth > 5)
            return;
        List<Type> owned = new ArrayList<>();
        for (Object item : types)
        {
            Type type = asType(item, context);
            if (type == null || type.getContextDef() == null || !seen.add(type))
                continue;
            if (type.eResource() != null)
            {
                for (Property property : type.getContextDef().getProperties())
                    mergeLevel(property.getTypes(), context, seen, merged, depth + 1);
                continue;
            }
            owned.add(type);
        }
        Map<String, List<Property>> sameName = new LinkedHashMap<>();
        for (Type type : owned)
            for (Property property : type.getContextDef().getProperties())
            {
                if (property.eResource() != null || property.getName() == null)
                    continue;
                sameName.computeIfAbsent(property.getName().toLowerCase(Locale.ROOT), key -> new ArrayList<>()).add(property);
            }
        for (List<Property> properties : sameName.values())
        {
            List<Type> tables = new ArrayList<>();
            for (Property property : properties)
                for (TypeItem item : property.getTypes())
                {
                    Type table = asType(item, context);
                    if (table != null && "ValueTable".equals(McoreUtil.getTypeName(table))) //$NON-NLS-1$
                        tables.add(table);
                }
            Type combined = tables.size() < 2 ? null : combineValueTables(tables, context);
            if (combined != null)
            {
                boolean placed = false;
                for (Property property : properties)
                {
                    if (valueTableCount(property, context) == 0)
                        continue;
                    Type target = placed ? (Type)org.eclipse.xtext.EcoreUtil2.cloneWithProxies(combined) : combined;
                    placed = true;
                    replaceValueTables(property, target, context);
                }
                if (merged.length() > 0)
                    merged.append(" | "); //$NON-NLS-1$
                merged.append(properties.get(0).getName()).append('=').append(rowPropertyNames(combined));
            }
            for (Property property : properties)
            {
                Iterable<?> nested = combined != null && valueTableCount(property, context) > 0
                    ? List.of(combined) : property.getTypes();
                mergeLevel(nested, context, seen, merged, depth + 1);
            }
        }
    }

    private static int valueTableCount(Property property, EObject context)
    {
        int count = 0;
        for (TypeItem item : property.getTypes())
        {
            Type table = asType(item, context);
            if (table != null && "ValueTable".equals(McoreUtil.getTypeName(table))) //$NON-NLS-1$
                count++;
        }
        return count;
    }

    /** Копия самой полной таблицы плюс колонки остальных. {@code null} — строка осталась общим объектом платформы. */
    private static Type combineValueTables(List<Type> tables, EObject context)
    {
        Type primary = tables.get(0);
        int best = rowPropertyNames(primary).length();
        for (int i = 1; i < tables.size(); i++)
        {
            int length = rowPropertyNames(tables.get(i)).length();
            if (length > best)
            {
                best = length;
                primary = tables.get(i);
            }
        }
        Type copy = (Type)org.eclipse.xtext.EcoreUtil2.cloneWithProxies(primary);
        Type row = ownedRow(copy);
        if (row == null || row.getContextDef() == null || row.getContextDef().eResource() != null)
            return null;
        Set<String> present = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Property property : row.getContextDef().getProperties())
            if (property.getName() != null)
                present.add(property.getName());
        Type columns = columnCollection(copy);
        for (Type table : tables)
        {
            Type sourceRow = rowOf(table, context);
            if (sourceRow == null || sourceRow.getContextDef() == null)
                continue;
            for (Property property : sourceRow.getContextDef().getProperties())
            {
                if (property.getName() == null || "ColumnName".equals(property.getName()) //$NON-NLS-1$
                    || !present.add(property.getName()))
                    continue;
                DerivedProperty added = copyColumn(property, context);
                row.getContextDef().getProperties().add(added);
                if (columns != null && columns.getContextDef() != null && columns.eResource() == null
                    && org.eclipse.emf.ecore.util.EcoreUtil.isAncestor(copy, columns))
                    columns.getContextDef().getProperties().add(columnMember(added, columns));
            }
        }
        return copy;
    }

    private static Type ownedRow(Type table)
    {
        Type row = rowOf(table, table);
        if (row == null)
            return null;
        if (org.eclipse.emf.ecore.util.EcoreUtil.isAncestor(table, row) && row.eResource() == null)
            return row;
        Type copy = (Type)org.eclipse.xtext.EcoreUtil2.cloneWithProxies(row);
        com._1c.g5.v8.dt.mcore.TypeContainerDef def = McoreFactory.eINSTANCE.createTypeContainerDef();
        def.getTypes().add(copy);
        table.setCollectionElementTypes(def);
        return copy.eResource() == null ? copy : null;
    }

    private static Type rowOf(Type table, EObject context)
    {
        TypeContainer elements = table.getCollectionElementTypes();
        if (elements == null)
            return null;
        for (TypeItem item : elements.allTypes())
        {
            Type row = asType(item, context);
            if (row != null && row.getContextDef() != null)
                return row;
        }
        return null;
    }

    private static Type columnCollection(Type table)
    {
        TypeContainer container = com._1c.g5.v8.dt.bsl.typesystem.ValueTableDynamicContextDefProvider
            .getColumnCollectionType(table);
        if (container == null || container.allTypes().isEmpty() || !(container.allTypes().get(0) instanceof Type columns))
            return null;
        if (org.eclipse.emf.ecore.util.EcoreUtil.isAncestor(table, columns) && columns.eResource() == null)
            return columns;
        Type copy = (Type)org.eclipse.xtext.EcoreUtil2.cloneWithProxies(
            columns.eIsProxy() ? asType(columns, table) : columns);
        if (copy == null || copy.eResource() != null || table.getContextDef() == null)
            return null;
        com._1c.g5.v8.dt.mcore.TypeContainerDef def = McoreFactory.eINSTANCE.createTypeContainerDef();
        def.getTypes().add(copy);
        for (Property property : table.getContextDef().getProperties())
            if ("Columns".equals(property.getName())) //$NON-NLS-1$
                property.setTypeContainer(def);
        return copy;
    }

    private static DerivedProperty copyColumn(Property source, EObject context)
    {
        DerivedProperty copy = McoreFactory.eINSTANCE.createDerivedProperty();
        copy.setName(source.getName());
        copy.setNameRu(source.getNameRu() == null ? source.getName() : source.getNameRu());
        copy.setReadable(true);
        copy.setWritable(true);
        com._1c.g5.v8.dt.mcore.TypeContainerRef types = McoreFactory.eINSTANCE.createTypeContainerRef();
        for (TypeItem item : source.getTypes())
        {
            Type resolved = asType(item, context);
            if (resolved != null)
            {
                try
                {
                    types.getTypes().add((TypeItem)EcoreUtil.copy(resolved));
                }
                catch (RuntimeException ignored)
                {
                    // Тип колонки не копируется — колонка остаётся без типа, имя сохраняется.
                }
            }
        }
        copy.setTypeContainer(types);
        if (source instanceof DerivedProperty derived && derived.getSource() != null)
            copy.setSource(derived.getSource());
        return copy;
    }

    private static DerivedProperty columnMember(DerivedProperty column, Type columns)
    {
        DerivedProperty member = EcoreUtil.copy(column);
        TypeItem sample = null;
        for (Property property : columns.getContextDef().getProperties())
            if (!property.getTypes().isEmpty())
            {
                sample = property.getTypes().get(0);
                break;
            }
        if (sample != null)
        {
            com._1c.g5.v8.dt.mcore.TypeContainerRef types = McoreFactory.eINSTANCE.createTypeContainerRef();
            EObject resolved = sample.eIsProxy() ? EcoreUtil.resolve(sample, columns) : sample;
            if (resolved instanceof TypeItem typeItem && !typeItem.eIsProxy())
                types.getTypes().add((TypeItem)EcoreUtil.copy(typeItem));
            member.setTypeContainer(types);
        }
        member.setWritable(false);
        return member;
    }

    private static void replaceValueTables(Property property, Type table, EObject context)
    {
        com._1c.g5.v8.dt.mcore.TypeContainerDef def = McoreFactory.eINSTANCE.createTypeContainerDef();
        boolean placed = false;
        for (TypeItem item : new ArrayList<>(property.getTypes()))
        {
            Type type = asType(item, context);
            if (type != null && "ValueTable".equals(McoreUtil.getTypeName(type))) //$NON-NLS-1$
            {
                if (!placed)
                {
                    def.getTypes().add(table);
                    placed = true;
                }
                continue;
            }
            if (item.eIsProxy())
                continue;
            def.getTypes().add(item);
        }
        if (!placed)
            def.getTypes().add(table);
        property.setTypeContainer(def);
    }

    private static Type asType(Object item, EObject context)
    {
        if (!(item instanceof TypeItem typeItem))
            return null;
        EObject resolved = typeItem;
        if (typeItem.eIsProxy() && context != null && context.eResource() != null)
        {
            EObject next = EcoreUtil.resolve(typeItem, context);
            if (next != null)
                resolved = next;
        }
        return resolved instanceof Type type && !type.eIsProxy() ? type : null;
    }

    /** {@code null} — в типах нет таблицы значений. Имена — свойства строки, таблицы разделены {@code |}. */
    private static String tableColumns(Iterable<?> types, EObject context)
    {
        StringBuilder names = new StringBuilder();
        boolean[] present = { false };
        Set<EObject> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        collectTableColumns(types, context, names, present, seen, 0);
        return present[0] ? names.toString() : null;
    }

    private static void collectTableColumns(Iterable<?> types, EObject context, StringBuilder names,
        boolean[] present, Set<EObject> seen, int depth)
    {
        if (types == null || depth > 5)
            return;
        for (Object item : types)
        {
            if (!(item instanceof TypeItem typeItem))
                continue;
            EObject resolved = typeItem;
            if (typeItem.eIsProxy() && context != null && context.eResource() != null)
            {
                EObject next = EcoreUtil.resolve(typeItem, context);
                if (next != null)
                    resolved = next;
            }
            if (!(resolved instanceof Type type) || type.eIsProxy() || !seen.add(type))
                continue;
            String typeName = McoreUtil.getTypeName(type);
            if ("ValueTable".equals(typeName) || "ValueTree".equals(typeName)) //$NON-NLS-1$ //$NON-NLS-2$
            {
                present[0] = true;
                if (names.length() > 0)
                    names.append(" | "); //$NON-NLS-1$
                names.append(rowPropertyNames(type));
                continue;
            }
            if (type.getContextDef() != null)
                for (Property property : type.getContextDef().getProperties())
                    collectTableColumns(property.getTypes(), context, names, present, seen, depth + 1);
            if (type.getCollectionElementTypes() != null)
                collectTableColumns(type.getCollectionElementTypes().allTypes(), context, names, present, seen,
                    depth + 1);
        }
    }

    private static String rowPropertyNames(Type table)
    {
        TreeSet<String> columns = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        if (table.getCollectionElementTypes() == null)
            return ""; //$NON-NLS-1$
        for (TypeItem rowItem : table.getCollectionElementTypes().allTypes())
        {
            if (!(rowItem instanceof Type row) || row.eIsProxy() || row.getContextDef() == null)
                continue;
            for (Property property : row.getContextDef().getProperties())
                if (property.getName() != null)
                    columns.add(property.getName());
        }
        return String.join(",", columns); //$NON-NLS-1$
    }

    private static Object afterBinaryTypes(Object[] args)
    {
        BinaryExpression expression = (BinaryExpression)args[1];
        // Штатный _compute уже вычислил левую часть выражения.
        @SuppressWarnings("unchecked")
        List<TypeItem> left = (List<TypeItem>)args[0];
        if (expression.getOperation() == BinaryOperation.MINUS)
            return subtractionTypes(left, expression, (TypesComputer)args[3], (Environments)args[4],
                (IRuntimeVersionSupport)args[2]);
        if (expression.getOperation() != BinaryOperation.PLUS)
            return left;

        // Для пустой левой части или Arbitrary EDT теряет строковый вариант.
        boolean unknown = left.isEmpty();
        for (TypeItem item : left)
        {
            String name = McoreUtil.getTypeName(item);
            unknown |= name == null || "Arbitrary".equals(name); //$NON-NLS-1$
        }
        if (!unknown)
            return args[0];
        List<TypeItem> result = new ArrayList<>(left);
        IEObjectProvider provider = typeProvider(expression, (IRuntimeVersionSupport)args[2]);
        for (String name : List.of("Number", "String")) //$NON-NLS-1$ //$NON-NLS-2$
            if (result.stream().noneMatch(item -> name.equals(McoreUtil.getTypeName(item))))
                result.addAll(BslUtil.getTypeByName(name, provider));
        return result;
    }

    private static List<TypeItem> subtractionTypes(List<TypeItem> left, BinaryExpression expression,
        TypesComputer computer, Environments environments, IRuntimeVersionSupport versions)
    {
        if (left.stream().noneMatch(BslTypesComputerHook::isDate))
            return left;

        List<TypeItem> right = computer.computeTypes(expression.getRight(), environments);
        if (right.stream().noneMatch(BslTypesComputerHook::isDate))
            return left;

        // Для вычитания EDT выводит Number из пустого набора или из любого типа кроме Date.
        if (right.stream().allMatch(BslTypesComputerHook::isDate))
            return left.stream().filter(item -> !isDate(item)).toList();

        List<TypeItem> result = new ArrayList<>(left);
        if (left.stream().allMatch(BslTypesComputerHook::isDate))
            result.addAll(BslUtil.getTypeByName("Number", typeProvider(expression, versions))); //$NON-NLS-1$
        return result;
    }

    private static boolean isDate(TypeItem item)
    {
        return "Date".equals(McoreUtil.getTypeName(item)); //$NON-NLS-1$
    }

    private static IEObjectProvider typeProvider(BinaryExpression expression, IRuntimeVersionSupport versions)
    {
        Version version = versions.getRuntimeVersionOrDefault(expression, Version.LATEST);
        return IEObjectProvider.Registry.INSTANCE.get(McorePackage.Literals.TYPE_ITEM, version);
    }

    /**
     * Возврат метода EDT → Function({результат, аргумент 1, versionSupport, this, аргумент 2}).
     * Для бинарного выражения перехватывается результат штатного computeTypes левой части.
     * У метода с единственным аргументом последний элемент массива — null.
     */
    static byte[] transformReturnCallback(String className, byte[] bytes, String method, String descriptor,
        String callback)
    {
        String owner = className.replace('.', '/');
        String cast = org.objectweb.asm.Type.getReturnType(descriptor).getInternalName();
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        AtomicBoolean touched = new AtomicBoolean();
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer)
        {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions)
            {
                MethodVisitor mv = super.visitMethod(access, name, desc, signature, exceptions);
                if (!method.equals(name) || !descriptor.equals(desc))
                    return mv;
                return new MethodVisitor(Opcodes.ASM9, mv)
                {
                    @Override
                    public void visitMethodInsn(int opcode, String calledOwner, String calledName,
                        String calledDescriptor, boolean isInterface)
                    {
                        super.visitMethodInsn(opcode, calledOwner, calledName, calledDescriptor, isInterface);
                        if (CALLBACK.equals(callback) && owner.equals(calledOwner)
                            && "computeTypes".equals(calledName) //$NON-NLS-1$
                            && "(Lorg/eclipse/emf/ecore/EObject;Lcom/_1c/g5/v8/dt/mcore/util/Environments;)Ljava/util/List;".equals(calledDescriptor)) //$NON-NLS-1$
                            emitCallback();
                    }

                    @Override
                    public void visitInsn(int opcode)
                    {
                        if (opcode == Opcodes.ARETURN && !CALLBACK.equals(callback))
                            emitCallback();
                        super.visitInsn(opcode);
                    }

                    private void emitCallback()
                    {
                        super.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        super.visitLdcInsn(callback);
                        super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        super.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Function"); //$NON-NLS-1$
                        super.visitInsn(Opcodes.SWAP);
                        super.visitInsn(Opcodes.ICONST_5);
                        super.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/Object"); //$NON-NLS-1$
                        super.visitInsn(Opcodes.DUP_X1);
                        super.visitInsn(Opcodes.SWAP);
                        super.visitInsn(Opcodes.ICONST_0);
                        super.visitInsn(Opcodes.SWAP);
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitInsn(Opcodes.DUP);
                        super.visitInsn(Opcodes.ICONST_1);
                        super.visitVarInsn(Opcodes.ALOAD, 1);
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitInsn(Opcodes.DUP);
                        super.visitInsn(Opcodes.ICONST_2);
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitFieldInsn(Opcodes.GETFIELD, owner, "versionSupport", "Lcom/_1c/g5/v8/dt/platform/version/IRuntimeVersionSupport;"); //$NON-NLS-1$ //$NON-NLS-2$
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitInsn(Opcodes.DUP);
                        super.visitInsn(Opcodes.ICONST_3);
                        super.visitVarInsn(Opcodes.ALOAD, 0);
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitInsn(Opcodes.DUP);
                        super.visitInsn(Opcodes.ICONST_4);
                        if (org.objectweb.asm.Type.getArgumentTypes(descriptor).length > 1)
                            super.visitVarInsn(Opcodes.ALOAD, 2);
                        else
                            super.visitInsn(Opcodes.ACONST_NULL);
                        super.visitInsn(Opcodes.AASTORE);
                        super.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Function", "apply", "(Ljava/lang/Object;)Ljava/lang/Object;", true); //$NON-NLS-1$ //$NON-NLS-2$ //$NON-NLS-3$
                        super.visitTypeInsn(Opcodes.CHECKCAST, cast);
                        touched.set(true);
                    }
                };
            }
        }, 0);
        return touched.get() ? writer.toByteArray() : null;
    }

    private static final class ComputerTransformer implements ClassFileTransformer
    {
        @Override
        public byte[] transform(ClassLoader loader, String name, Class<?> redefining, ProtectionDomain domain, byte[] bytes)
        {
            if (!TARGET.replace('.', '/').equals(name))
                return null;
            byte[] binary = transformReturnCallback(TARGET, bytes, "_compute", DESCRIPTOR, CALLBACK); //$NON-NLS-1$
            byte[] exported = transformReturnCallback(TARGET, binary != null ? binary : bytes, "_compute", //$NON-NLS-1$
                EXPORT_DESCRIPTOR, EXPORT_CALLBACK);
            return exported != null ? exported : binary;
        }
    }
}
