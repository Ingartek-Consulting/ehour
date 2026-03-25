package net.rrm.ehour.ui.admin.backup.backup;

import net.rrm.ehour.backup.service.backup.DatabaseBackupService;
import net.rrm.ehour.ui.common.BaseSpringWebAppTester;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class BackupDbPanelTest extends BaseSpringWebAppTester {
    @Mock
    private DatabaseBackupService exportService;

    @BeforeEach
    public void init() throws Exception {
        getMockContext().putBean("databaseBackupService", exportService);
    }

    private BackupDbPanel startPanel() {
        return tester.startComponentInPage(BackupDbPanel.class);
    }

    @Test
    public void shouldClickBackupLink() {
        when(exportService.exportDatabase()).thenReturn("this should be xml".getBytes());

        startPanel();

        tester.clickLink("testObject:frame:frame_body:backupBorder:backupBorder_body:backupLink");
        tester.assertNoErrorMessage();
    }
}