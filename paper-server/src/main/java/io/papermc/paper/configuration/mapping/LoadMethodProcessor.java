package io.papermc.paper.configuration.mapping;

import java.lang.annotation.Annotation;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.objectmapping.meta.PostProcessor;
import org.spongepowered.configurate.serialize.SerializationException;

import static io.leangen.geantyref.GenericTypeReflector.erase;

/**
 * Post-processor factory invoking the methods marked with an annotation, like {@link PostLoad} or {@link SideEffect}.
 * Each method takes either no parameters, or a single one of the type the annotation allows.<
 *
 * @param <A> argument type
 */
public final class LoadMethodProcessor<A> implements PostProcessor.Factory {

    private final Class<? extends Annotation> annotation;
    private final Class<A> argumentType;
    private final A argument;

    public LoadMethodProcessor(final Class<? extends Annotation> annotation, final Class<A> argumentType, final A argument) {
        this.annotation = annotation;
        this.argumentType = argumentType;
        this.argument = argument;
    }

    @Override
    public @Nullable PostProcessor createProcessor(final Type type) throws SerializationException {
        final List<MethodHandle> methods = new ArrayList<>();
        for (Class<?> clazz = erase(type); clazz != null && clazz != Object.class; clazz = clazz.getSuperclass()) {
            for (final Method method : clazz.getDeclaredMethods()) {
                if (method.isAnnotationPresent(this.annotation)) {
                    methods.add(this.handle(type, method));
                }
            }
        }
        if (methods.isEmpty()) {
            return null;
        }
        return instance -> {
            for (final MethodHandle method : methods) {
                try {
                    if (method.type().parameterCount() == 1) {
                        method.invoke(instance);
                    } else {
                        method.invoke(instance, this.argument);
                    }
                } catch (final Throwable ex) {
                    throw new SerializationException(type, "Failure occurred in @" + this.annotation.getSimpleName() + " method " + method, ex);
                }
            }
        };
    }

    private MethodHandle handle(final Type type, final Method method) throws SerializationException {
        final String description = "@" + this.annotation.getSimpleName() + " method " + method;
        if (Modifier.isStatic(method.getModifiers())) {
            throw new SerializationException(type, description + " must not be static");
        }
        if (method.getParameterCount() > 1 || (method.getParameterCount() == 1 && method.getParameterTypes()[0] != this.argumentType)) {
            throw new SerializationException(type, description + " must take no parameters, or a single " + this.argumentType.getName());
        }
        try {
            method.setAccessible(true);
            return MethodHandles.lookup().unreflect(method);
        } catch (final IllegalAccessException ex) {
            throw new SerializationException(type, "Cannot access " + description, ex);
        }
    }
}
