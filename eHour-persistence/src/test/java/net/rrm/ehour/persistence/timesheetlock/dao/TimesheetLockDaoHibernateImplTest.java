package net.rrm.ehour.persistence.timesheetlock.dao;

import com.google.common.collect.Lists;
import net.rrm.ehour.domain.TimesheetLock;
import net.rrm.ehour.domain.UserObjectMother;
import net.rrm.ehour.persistence.dao.AbstractAnnotationDaoTest;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Date;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class TimesheetLockDaoHibernateImplTest extends AbstractAnnotationDaoTest {
    @Autowired
    private TimesheetLockDao timesheetLockDao;

    public TimesheetLockDaoHibernateImplTest() {
        super("dataset-timesheetlock.xml");
    }

    @Test
    public void shouldPersistWithoutExclusions() {
        Date startDate = new Date();
        TimesheetLock timesheetLock = new TimesheetLock(startDate, new Date());
        TimesheetLock id = timesheetLockDao.persist(timesheetLock);
        Assert.assertNotNull(id);

        TimesheetLock persistedLock = timesheetLockDao.findById(id.getLockId());
        assertEquals(startDate, persistedLock.getDateStart());
    }

    @Test
    public void shouldPersistWithExclusions() {
        Date startDate = new Date();
        TimesheetLock timesheetLock = new TimesheetLock(startDate, new Date());

        timesheetLock.setExcludedUsers(Lists.newArrayList(UserObjectMother.createUser()));
        TimesheetLock id = timesheetLockDao.persist(timesheetLock);
        Assert.assertNotNull(id);

        TimesheetLock persistedLock = timesheetLockDao.findById(id.getLockId());
        assertEquals(startDate, persistedLock.getDateStart());
    }

    @Test
    public void shouldFindMatching() {
        java.util.Calendar start = new java.util.GregorianCalendar(2013, 11 - 1, 3);
        List<TimesheetLock> locks = timesheetLockDao.findMatchingLock(start.plusDays(1).getTime(), start.plusDays(3).getTime());

        assertEquals(10, locks.get(0).getLockId().intValue());
    }

    @Test
    public void shouldNotFindMatchingBefore() {
        java.util.Calendar start = new java.util.GregorianCalendar(2013, 10 - 1, 3);
        List<TimesheetLock> locks = timesheetLockDao.findMatchingLock(start.plusDays(1).getTime(), start.plusDays(3).getTime());

        Assert.assertTrue(locks.isEmpty());
    }

    @Test
    public void shouldNotFindMatchingAfter() {
        java.util.Calendar start = new java.util.GregorianCalendar(2013, 12 - 1, 3);
        List<TimesheetLock> locks = timesheetLockDao.findMatchingLock(start.plusDays(1).getTime(), start.plusDays(3).getTime());

        Assert.assertTrue(locks.isEmpty());
    }

    @Test
    public void shouldFindMatchingOverlap() {
        java.util.Calendar start = new java.util.GregorianCalendar(2013, 12 - 1, 31);
        java.util.Calendar end = new java.util.GregorianCalendar(2014, 1 - 1, 31);
        List<TimesheetLock> locks = timesheetLockDao.findMatchingLock(start.getTime(), end.getTime());

        assertEquals(20, locks.get(0).getLockId().intValue());
    }

}
