package com.cjlu.hotel.model;

/**
 * Wraps another pricing strategy and modifies its result.
 *
 * <p>This is the piece that makes the pricing rules composable: the manager's seasonal
 * surcharge and the long-stay discount are two independent policies, and they can be
 * stacked in any order without either one knowing about the other.</p>
 */
public abstract class AbstractPricingDecorator implements PricingStrategy {

    private final PricingStrategy wrapped;

    protected AbstractPricingDecorator(PricingStrategy wrapped) {
        if (wrapped == null) {
            throw new IllegalArgumentException("a pricing decorator must wrap another strategy");
        }
        this.wrapped = wrapped;
    }

    /**
     * @return the strategy this decorator builds upon.
     */
    protected final PricingStrategy wrapped() {
        return wrapped;
    }

    @Override
    public String name() {
        return wrapped.name();
    }
}
