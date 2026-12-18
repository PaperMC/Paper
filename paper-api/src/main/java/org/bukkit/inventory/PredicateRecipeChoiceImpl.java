package org.bukkit.inventory;

import com.google.common.base.Preconditions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import org.jspecify.annotations.NullMarked;

@NullMarked
record PredicateRecipeChoiceImpl(Predicate<? super ItemStack> stackPredicate, List<ItemStack> exampleStacks) implements RecipeChoice.PredicateChoice {

    public PredicateRecipeChoiceImpl {
        Preconditions.checkArgument(stackPredicate != null, "The item predicate cannot be null");
        Preconditions.checkArgument(!exampleStacks.isEmpty(), "The example stacks cannot be empty");

        final ArrayList<ItemStack> exampleStackList = new ArrayList<>();
        for (final ItemStack exampleStack : exampleStacks) {
            Preconditions.checkArgument(exampleStack != null, "Cannot have null example stack");
            Preconditions.checkArgument(!exampleStack.isEmpty(), "Cannot have empty/air example stack");
            exampleStackList.add(exampleStack.clone());
        }

        exampleStacks = exampleStackList;
    }

    @Override
    public Predicate<? super ItemStack> getStackPredicate() {
        return this.stackPredicate;
    }

    @Override
    public ItemStack getItemStack() {
        return this.exampleStacks.getFirst().clone();
    }

    @Override
    public List<ItemStack> getExampleStacks() {
        return Collections.unmodifiableList(this.exampleStacks);
    }

    @SuppressWarnings({"MethodDoesntCallSuperMethod", "FunctionalExpressionCanBeFolded"})
    @Override
    public PredicateRecipeChoiceImpl clone() {
        return new PredicateRecipeChoiceImpl(this.stackPredicate::test, this.exampleStacks);
    }

    @Override
    public boolean test(final ItemStack itemStack) {
        return this.stackPredicate.test(itemStack);
    }

    @Override
    public RecipeChoice validate(final boolean allowEmptyRecipes) {
        return this;
    }
}
