import java.util.Objects;

/**
 * One proposed payment: the payer gives the receiver a positive amount.
 *
 * <p>This class is immutable. Once created, its values never change.
 * Names are trimmed. The amount is a whole currency amount stored as
 * {@code long}.</p>
 */
public class Settlement {

    private final String payer;
    private final String receiver;
    private final long amount;

    /**
     * Creates a payment.
     *
     * @param payer    who pays the money
     * @param receiver who receives the money
     * @param amount   the amount, must be greater than zero
     * @throws IllegalArgumentException if a name is null or blank, if payer and
     *         receiver are the same, or if the amount is zero or negative
     */
    public Settlement(String payer, String receiver, long amount) {
        if (payer == null || payer.isBlank()) {
            throw new IllegalArgumentException("Payer name must not be null or blank.");
        }
        if (receiver == null || receiver.isBlank()) {
            throw new IllegalArgumentException("Receiver name must not be null or blank.");
        }
        String cleanPayer = payer.trim();
        String cleanReceiver = receiver.trim();
        if (cleanPayer.equals(cleanReceiver)) {
            throw new IllegalArgumentException(
                    "Payer and receiver must be different: '" + cleanPayer + "'.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException(
                    "Settlement amount must be greater than zero, but was: " + amount);
        }
        this.payer = cleanPayer;
        this.receiver = cleanReceiver;
        this.amount = amount;
    }

    /** @return the name of the participant who pays */
    public String getPayer() {
        return payer;
    }

    /** @return the name of the participant who receives */
    public String getReceiver() {
        return receiver;
    }

    /** @return the amount paid, always greater than zero */
    public long getAmount() {
        return amount;
    }

    /** @return text such as "A pays B Rs. 200" */
    @Override
    public String toString() {
        return payer + " pays " + receiver + " Rs. " + amount;
    }

    /** Two settlements are equal if payer, receiver and amount are all equal. */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Settlement)) {
            return false;
        }
        Settlement that = (Settlement) other;
        return amount == that.amount
                && payer.equals(that.payer)
                && receiver.equals(that.receiver);
    }

    @Override
    public int hashCode() {
        return Objects.hash(payer, receiver, amount);
    }
}