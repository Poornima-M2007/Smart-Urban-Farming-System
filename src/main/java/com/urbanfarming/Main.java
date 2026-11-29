package com.urbanfarming;

import com.urbanfarming.alerts.AlertMonitorScheduler;
import com.urbanfarming.alerts.AlertService;
import com.urbanfarming.alerts.AlertServiceImpl;
import com.urbanfarming.dao.AlertDao;
import com.urbanfarming.dao.CropDao;
import com.urbanfarming.dao.IrrigationRecordDao;
import com.urbanfarming.dao.JdbcAlertDao;
import com.urbanfarming.dao.JdbcCropDao;
import com.urbanfarming.dao.JdbcIrrigationRecordDao;
import com.urbanfarming.dao.JdbcSensorReadingDao;
import com.urbanfarming.dao.SensorReadingDao;
import com.urbanfarming.database.DatabaseConfig;
import com.urbanfarming.database.DatabaseConnectionManager;
import com.urbanfarming.database.DatabaseInitializer;
import com.urbanfarming.exceptions.DatabaseException;
import com.urbanfarming.gui.MainFrame;
import com.urbanfarming.gui.UiTheme;
import com.urbanfarming.reports.CsvReportGenerator;
import com.urbanfarming.reports.ReportGenerator;
import com.urbanfarming.reports.TextSummaryReportGenerator;
import com.urbanfarming.service.CropService;
import com.urbanfarming.service.CropServiceImpl;
import com.urbanfarming.service.IrrigationService;
import com.urbanfarming.service.IrrigationServiceImpl;
import com.urbanfarming.service.MonitoringService;
import com.urbanfarming.service.MonitoringServiceImpl;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.util.List;

/**
 * Application entry point wiring database, DAO, service, alert, reporting,
 * and Swing GUI modules together.
 */
public class Main {

    public static void main(String[] args) {
        UiTheme.configureLookAndFeel();

        SwingUtilities.invokeLater(() -> {
            try {
                DatabaseConfig config = DatabaseConfig.loadDefault();
                DatabaseConnectionManager connectionManager = new DatabaseConnectionManager(config);
                DatabaseInitializer initializer = new DatabaseInitializer(connectionManager);
                initializer.initializeSchema();

                // Module 1: DAOs
                CropDao cropDao = new JdbcCropDao(connectionManager);
                SensorReadingDao sensorReadingDao = new JdbcSensorReadingDao(connectionManager);
                IrrigationRecordDao irrigationRecordDao = new JdbcIrrigationRecordDao(connectionManager);
                AlertDao alertDao = new JdbcAlertDao(connectionManager);

                // Module 4: Alerts & Reports
                AlertService alertService = new AlertServiceImpl(alertDao);
                List<ReportGenerator> reportGenerators = List.of(
                        new TextSummaryReportGenerator(),
                        new CsvReportGenerator()
                );

                // Module 2: Core Services
                CropService cropService = new CropServiceImpl(cropDao);
                MonitoringService monitoringService = new MonitoringServiceImpl(
                        sensorReadingDao, cropDao, alertService);
                IrrigationService irrigationService = new IrrigationServiceImpl(
                        irrigationRecordDao, cropDao, sensorReadingDao);

                AlertMonitorScheduler scheduler = new AlertMonitorScheduler(
                        cropService, monitoringService, irrigationService, alertService);

                // Module 3: Swing Desktop GUI
                MainFrame frame = new MainFrame(
                        cropService, monitoringService, irrigationService,
                        alertService, scheduler, reportGenerators);
                frame.setVisible(true);
            } catch (DatabaseException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Could not connect to or initialize MySQL.\n"
                                + "Verify MySQL is running and check src/main/resources/db.properties\n"
                                + "(or URBAN_FARMING_DB_URL / _USER / _PASSWORD environment variables).\n\n"
                                + "Details: " + ex.getMessage(),
                        "Database Startup Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}
