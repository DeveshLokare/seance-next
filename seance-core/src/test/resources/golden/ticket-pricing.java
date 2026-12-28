import dev.seance.runtime.*;

/**
 * Translated from COBOL program TICKET-PRICING by Seance.
 */
public final class TicketPricing {
    // L9: 01 WS-ORDER (group)
    // L10: 02 WS-DAY PIC 9(1)
    private final CobolNumeric wsDay = new CobolNumeric(1, 0, false);
    // L13: 02 WS-REQUEST (group)
    // L14: 05 WS-CHOICE PIC 9(1)
    private final CobolNumeric wsChoice = new CobolNumeric(1, 0, false);
    // L15: 05 WS-QUANTITY PIC 9(3)
    private final CobolNumeric wsQuantity = new CobolNumeric(3, 0, false);
    // L16: 05 WS-PRICE PIC 9(2)V9(2)
    private final CobolNumeric wsPrice = new CobolNumeric(2, 2, false);
    // L17: 02 WS-TOTALS (group)
    // L18: 05 WS-TICKETS PIC 9(4) VALUE ZERO
    private final CobolNumeric wsTickets = new CobolNumeric(4, 0, false);
    // L19: 05 WS-AMOUNT PIC 9(4)V9(2) VALUE ZERO
    private final CobolNumeric wsAmount = new CobolNumeric(4, 2, false);
    // L20: 05 WS-DISCOUNT PIC 9(4)V9(2) VALUE ZERO
    private final CobolNumeric wsDiscount = new CobolNumeric(4, 2, false);
    // L21: 77 WS-STATUS PIC X(1) VALUE 'O'
    private final CobolAlphanumeric wsStatus = new CobolAlphanumeric(1, "O");

    public static void main(String[] args) {
        try {
            new TicketPricing().run();
        } catch (StopRun stop) {
            // STOP RUN or GOBACK ended the program.
        }
    }

    /** Runs the paragraphs in source order, as COBOL falls through from one to the next. */
    private void run() {
        mainPara();
        serveCustomer();
        findPrice();
        addTickets();
        groupDiscount();
    }

    // L24: MAIN-PARA.
    private void mainPara() {
        // L25: DISPLAY 'DAY OF VISIT (1 = MONDAY): ' WITH NO ADVANCING
        CobolIO.displayNoAdvancing("DAY OF VISIT (1 = MONDAY): ");
        // L26: ACCEPT WS-DAY
        CobolIO.acceptInto(wsDay);
        // L27: IF NOT WS-WEEKDAY AND NOT WS-WEEKEND
        if (!isWsWeekday() && !isWsWeekend()) {
            // L28: SET WS-WEEKEND TO TRUE
            wsDay.store(CobolMath.decimal("6"));
            // L29: DISPLAY 'NO SUCH DAY, USING DAY ' WS-DAY
            CobolIO.display("NO SUCH DAY, USING DAY ", wsDay);
        }
        // L31: PERFORM SERVE-CUSTOMER UNTIL WS-ORDER-CLOSED
        while (!(isWsOrderClosed())) {
            serveCustomer();
        }
        // L32: PERFORM GROUP-DISCOUNT
        groupDiscount();
        // L33: DISPLAY 'TICKETS:  ' WS-TICKETS
        CobolIO.display("TICKETS:  ", wsTickets);
        // L34: DISPLAY 'DISCOUNT: ' WS-DISCOUNT
        CobolIO.display("DISCOUNT: ", wsDiscount);
        // L35: DISPLAY 'TO PAY:   ' WS-AMOUNT
        CobolIO.display("TO PAY:   ", wsAmount);
        // L36: STOP RUN
        StopRun.raise();
    }

    // L37: SERVE-CUSTOMER.
    private void serveCustomer() {
        // L38: DISPLAY '1 ADULT  2 CHILD  3 SENIOR  0 PAY: ' WITH NO ADVANCING
        CobolIO.displayNoAdvancing("1 ADULT  2 CHILD  3 SENIOR  0 PAY: ");
        // L40: ACCEPT WS-CHOICE
        CobolIO.acceptInto(wsChoice);
        // L41: EVALUATE WS-CHOICE
        if (wsChoice.value().compareTo(CobolMath.decimal("0")) == 0) {
            // L42: WHEN 0
            // L43: SET WS-ORDER-CLOSED TO TRUE
            wsStatus.store("C");
        } else if (wsChoice.value().compareTo(CobolMath.decimal("1")) >= 0
                && wsChoice.value().compareTo(CobolMath.decimal("3")) <= 0) {
            // L44: WHEN 1 THRU 3
            // L45: PERFORM FIND-PRICE
            findPrice();
            // L46: PERFORM ADD-TICKETS
            addTickets();
        } else {
            // L47: WHEN OTHER
            // L48: DISPLAY 'PLEASE CHOOSE 0 TO 3'
            CobolIO.display("PLEASE CHOOSE 0 TO 3");
        }
    }

    // L51: FIND-PRICE.
    private void findPrice() {
        // L52: EVALUATE WS-CHOICE ALSO TRUE
        if (wsChoice.value().compareTo(CobolMath.decimal("3")) == 0 && isWsWeekday()) {
            // L53: WHEN 3 ALSO WS-WEEKDAY
            // L54: MOVE 9.00 TO WS-PRICE
            wsPrice.store(CobolMath.decimal("9.00"));
        } else if (wsChoice.value().compareTo(CobolMath.decimal("1")) == 0 && isWsWeekend()) {
            // L55: WHEN 1 ALSO WS-WEEKEND
            // L56: MOVE 14.50 TO WS-PRICE
            wsPrice.store(CobolMath.decimal("14.50"));
        } else if (wsChoice.value().compareTo(CobolMath.decimal("1")) == 0
                || wsChoice.value().compareTo(CobolMath.decimal("3")) == 0) {
            // L57: WHEN 1 ALSO ANY
            // L58: WHEN 3 ALSO ANY
            // L59: MOVE 12.00 TO WS-PRICE
            wsPrice.store(CobolMath.decimal("12.00"));
        } else {
            // L60: WHEN OTHER
            // L61: MOVE 6.50 TO WS-PRICE
            wsPrice.store(CobolMath.decimal("6.50"));
        }
    }

    // L64: ADD-TICKETS.
    private void addTickets() {
        // L65: DISPLAY 'HOW MANY: ' WITH NO ADVANCING
        CobolIO.displayNoAdvancing("HOW MANY: ");
        // L66: ACCEPT WS-QUANTITY
        CobolIO.acceptInto(wsQuantity);
        // L67: COMPUTE WS-AMOUNT = WS-AMOUNT + WS-QUANTITY * WS-PRICE
        if (wsAmount.tryStore(wsAmount.value().add(wsQuantity.value().multiply(wsPrice.value())))) {
            // NOT ON SIZE ERROR
            // L71: ADD WS-QUANTITY TO WS-TICKETS
            wsTickets.store(wsTickets.value().add(wsQuantity.value()));
            // L72: DISPLAY 'PRICE EACH ' WS-PRICE ', SO FAR ' WS-AMOUNT
            CobolIO.display("PRICE EACH ", wsPrice, ", SO FAR ", wsAmount);
        } else {
            // ON SIZE ERROR
            // L69: DISPLAY 'ORDER TOO LARGE, TICKETS NOT ADDED'
            CobolIO.display("ORDER TOO LARGE, TICKETS NOT ADDED");
        }
    }

    // L74: GROUP-DISCOUNT.
    private void groupDiscount() {
        // L75: EVALUATE TRUE
        if (wsTickets.value().compareTo(CobolMath.decimal("0")) == 0) {
            // L76: WHEN WS-TICKETS = 0
            // L77: DISPLAY 'NO TICKETS SOLD'
            CobolIO.display("NO TICKETS SOLD");
        } else if (wsTickets.value().compareTo(CobolMath.decimal("50")) >= 0) {
            // L78: WHEN WS-TICKETS >= 50
            // L79: COMPUTE WS-DISCOUNT ROUNDED = WS-AMOUNT * 0.20
            wsDiscount.storeRounded(wsAmount.value().multiply(CobolMath.decimal("0.20")));
        } else if (wsTickets.value().compareTo(CobolMath.decimal("10")) >= 0) {
            // L80: WHEN WS-TICKETS >= 10
            // L81: COMPUTE WS-DISCOUNT ROUNDED = WS-AMOUNT * 0.10
            wsDiscount.storeRounded(wsAmount.value().multiply(CobolMath.decimal("0.10")));
        } else {
            // L82: WHEN OTHER
            // L83: CONTINUE
        }
        // L85: SUBTRACT WS-DISCOUNT FROM WS-AMOUNT
        wsAmount.store(wsAmount.value().subtract(wsDiscount.value()));
    }

    // L11: 88 WS-WEEKDAY VALUE 1 THRU 5
    private boolean isWsWeekday() {
        return wsDay.value().compareTo(CobolMath.decimal("1")) >= 0
                && wsDay.value().compareTo(CobolMath.decimal("5")) <= 0;
    }

    // L12: 88 WS-WEEKEND VALUE 6 7
    private boolean isWsWeekend() {
        return wsDay.value().compareTo(CobolMath.decimal("6")) == 0
                || wsDay.value().compareTo(CobolMath.decimal("7")) == 0;
    }

    // L22: 88 WS-ORDER-CLOSED VALUE 'C'
    private boolean isWsOrderClosed() {
        return CobolAlphanumeric.compare(wsStatus.value(), "C") == 0;
    }
}
