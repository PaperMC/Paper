package org.bukkit.attribute;

import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.mockito.Mockito;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class AttributeInstanceTest {

    private static AttributeModifier modifier(String key) {
        return new AttributeModifier(NamespacedKey.fromString(key), 1.0, AttributeModifier.Operation.ADD_NUMBER);
    }

    private static AttributeInstance mockInstance() {
        return mock(AttributeInstance.class, Mockito.withSettings().defaultAnswer(Answers.CALLS_REAL_METHODS));
    }

    @Test
    public void addModifierIfAbsentAddsMissingModifier() {
        AttributeInstance instance = mockInstance();
        AttributeModifier modifier = modifier("paper:test");
        when(instance.getModifier(modifier.getKey())).thenReturn(null);

        instance.addModifierIfAbsent(modifier);

        verify(instance).addModifier(modifier);
    }

    @Test
    public void addModifierIfAbsentKeepsExistingModifier() {
        AttributeInstance instance = mockInstance();
        AttributeModifier modifier = modifier("paper:test");
        when(instance.getModifier(modifier.getKey())).thenReturn(modifier);

        instance.addModifierIfAbsent(modifier);

        verify(instance, never()).addModifier(any());
    }

    @Test
    public void addTransientModifierIfAbsentAddsMissingModifier() {
        AttributeInstance instance = mockInstance();
        AttributeModifier modifier = modifier("paper:test");
        when(instance.getModifier(modifier.getKey())).thenReturn(null);

        instance.addTransientModifierIfAbsent(modifier);

        verify(instance).addTransientModifier(modifier);
    }

    @Test
    public void addTransientModifierIfAbsentKeepsExistingModifier() {
        AttributeInstance instance = mockInstance();
        AttributeModifier modifier = modifier("paper:test");
        when(instance.getModifier(modifier.getKey())).thenReturn(modifier);

        instance.addTransientModifierIfAbsent(modifier);

        verify(instance, never()).addTransientModifier(any());
    }
}
