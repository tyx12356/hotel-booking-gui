package com.cjlu.hotel.app;

import com.cjlu.hotel.dao.DaoFactory;
import com.cjlu.hotel.db.Database;
import com.cjlu.hotel.exception.HotelException;
import com.cjlu.hotel.service.AuthService;
import com.cjlu.hotel.service.BookingService;
import com.cjlu.hotel.service.GuestService;
import com.cjlu.hotel.service.PricingService;
import com.cjlu.hotel.service.ReportService;
import com.cjlu.hotel.service.RoomService;

import java.nio.file.Path;

/**
 * Composition root of the application.
 *
 * <p>All wiring - which DAO backs which service, which services share a DAO - happens here
 * and nowhere else. The services receive their collaborators through their constructors and
 * only ever see interfaces ({@code GuestDao}, {@code RoomDao}, ...), so they can be
 * exercised against a throw-away database in the tests, and neither the console nor the
 * Swing window ever has to build anything.</p>
 *
 * <p>Compared with Project 1 the wiring changed in exactly two places: the repositories
 * became DAOs backed by Derby, and the database itself has to be started and stopped. The
 * business services were not touched, which is the point of putting them behind
 * interfaces.</p>
 */
public class AppContext {

    private final Database database;
    private final DaoFactory daos;

    private final GuestService guestService;
    private final AuthService authService;
    private final RoomService roomService;
    private final PricingService pricingService;
    private final BookingService bookingService;
    private final ReportService reportService;

    private AppContext(Database database, DaoFactory daos, GuestService guestService,
                       AuthService authService, RoomService roomService,
                       PricingService pricingService, BookingService bookingService,
                       ReportService reportService) {
        this.database = database;
        this.daos = daos;
        this.guestService = guestService;
        this.authService = authService;
        this.roomService = roomService;
        this.pricingService = pricingService;
        this.bookingService = bookingService;
        this.reportService = reportService;
    }

    /**
     * Starts (or reuses) the application database in {@code dataDirectory}, creates the
     * schema when it is missing, seeds a new hotel on the very first run and wires the whole
     * object graph.
     *
     * @param dataDirectory folder that holds the Derby database
     * @throws HotelException when the hotel cannot be prepared
     */
    public static AppContext bootstrap(Path dataDirectory) throws HotelException {
        return wire(Database.start(dataDirectory));
    }

    /**
     * Wires the application around an already open database. Used by the tests, which give
     * every test class its own throw-away database folder.
     *
     * @param database an open database
     * @throws HotelException when the hotel cannot be prepared
     */
    public static AppContext open(Database database) throws HotelException {
        return wire(database);
    }

    private static AppContext wire(Database database) throws HotelException {
        DaoFactory daos = new DaoFactory(database);

        DataInitializer.seedIfEmpty(daos.rooms(), daos.staff());

        GuestService guestService = new GuestService(daos.guests());
        AuthService authService = new AuthService(daos.staff());
        RoomService roomService = new RoomService(daos.rooms(), daos.bookings());
        PricingService pricingService = new PricingService(daos.settings());
        BookingService bookingService = new BookingService(daos.bookings(), daos.payments(),
                guestService, roomService, pricingService);
        ReportService reportService = new ReportService(daos.rooms(), daos.bookings(),
                daos.payments());

        return new AppContext(database, daos, guestService, authService, roomService,
                pricingService, bookingService, reportService);
    }

    /**
     * @return the open database, so the window can show where the data lives and shut it
     *         down when the application closes
     */
    public Database database() {
        return database;
    }

    public DaoFactory daos() {
        return daos;
    }

    /**
     * @return the folder holding the Derby files, shown in the window title
     */
    public Path dataDirectory() {
        return database.home();
    }

    public GuestService guests() {
        return guestService;
    }

    public AuthService auth() {
        return authService;
    }

    public RoomService rooms() {
        return roomService;
    }

    public PricingService pricing() {
        return pricingService;
    }

    public BookingService bookings() {
        return bookingService;
    }

    public ReportService reports() {
        return reportService;
    }

    /**
     * Shuts the embedded database down. Called once when the application closes.
     */
    public void close() {
        database.close();
    }
}
