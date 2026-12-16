package com.smriti.qa.testcases;

import java.io.File;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import com.smriti.qa.basepage.BasePage;
import com.smriti.qa.pages.FileUploadStatusPage;
import com.smriti.qa.pages.HomePage;
import com.smriti.qa.pages.LoginPage;
import com.smriti.qa.util.CurrDataValidator;

public class FileUploadStatusPageTest extends BasePage{

	LoginPage lp;
	HomePage hp;
	FileUploadStatusPage fusp;
	
	public FileUploadStatusPageTest() {
		super();
	}
	
	@BeforeMethod
	public void setup() {
		initialization();
		lp = new LoginPage();
		hp = lp.loginViaInternalUser();
		fusp = hp.validateFileUploadStatusPage();
	}
	
	@AfterMethod 
	public void tearDown() {
		driver.quit();
	}
	
	
	@Test(priority=1)
	public void valitdatemain() {
		String name = fusp.validateHeading();
		Assert.assertEquals("File Upload Status", name);
	}
	
	@Test(priority=1)
	public void valitdateHeading() {
		String name = fusp.validateHeading();
		Assert.assertEquals("File Upload Status", name);
	}
	
	@Test(priority=2)
	public void valitdateMainFileBox() {
		Assert.assertTrue(fusp.validateFileUploadBox());
	}
	
	@Test(priority=3)
	public void valitdateMonthField() {
		Assert.assertTrue(fusp.validateMonthField());
	}
	
	@Test(priority=4)
	public void valitdateYearField() {
		Assert.assertTrue(fusp.validateYearField());
	}
	
	@Test(priority=5)
	public void valitdateCurDownloadBtn() {
		Assert.assertTrue(fusp.ValidateCurDownloadBtn());
	}
	
	@Test(priority=6)
	public void valitdateHistoryBasedDownloadBtn() {
		Assert.assertTrue(fusp.ValidateHistoryBaedDownloadBtn());
	}
	
	@Test(priority=7)
	public void valitdateMonthPickerCal() {
		Assert.assertTrue(fusp.validateMonthPickerField());
	}
	
	@Test(priority=8)
	public void valitdateYearPickerCal() {
		Assert.assertTrue(fusp.validateMyYearPickerField());
	}
	

	@Test(priority=9)
	public void validateFileUploadFilCureDownload() throws Exception {
		String month = prop.getProperty("fileUploadStatusMonth").trim();
		String year = prop.getProperty("fileUploadStatusYear").trim();

		File csv = fusp.validateCurFileDownload(month, year);
		Assert.assertTrue(csv.length() > 0, "Downloaded file khaali hai");

		String mmyyyy = String.format("%02d", Integer.parseInt(month)) + year;   // e.g. 102026
		int bad = CurrDataValidator.validate(csv, mmyyyy,
				prop.getProperty("ck.url").trim(),
				prop.getProperty("ck.user").trim(),
				prop.getProperty("ck.password").trim(),
				prop.getProperty("ck.energy.db").trim(),
				prop.getProperty("ck.master.db").trim(),
				prop.getProperty("pg.hostport").trim(),
				prop.getProperty("pg.db").trim(),
				prop.getProperty("pg.user").trim(),
				prop.getProperty("pg.password").trim());
		Assert.assertEquals(bad, 0, "Mismatch hai, dekho downloads folder ki validation_mismatches.<datetime>.csv");
	}
	
	

	@Test(priority=10)
	public void validateFileUploadHistoryDownload() throws Exception {
		String month = prop.getProperty("fileUploadStatusMonth").trim();
		String year = prop.getProperty("fileUploadStatusYear").trim();

		File csv = fusp.validateHistoryFileDownload(month, year);
		Assert.assertTrue(csv.length() > 0, "History file khaali hai");
		System.out.println("History file saved: " + csv.getAbsolutePath());

		String mmyyyy = String.format("%02d", Integer.parseInt(month)) + year;
		int bad = CurrDataValidator.validateHistory(csv, mmyyyy,
				prop.getProperty("ck.url").trim(),
				prop.getProperty("ck.user").trim(),
				prop.getProperty("ck.password").trim(),
				prop.getProperty("ck.energy.db").trim(),
				prop.getProperty("ck.master.db").trim(),
				prop.getProperty("pg.hostport").trim(),
				prop.getProperty("pg.db").trim(),
				prop.getProperty("pg.user").trim(),
				prop.getProperty("pg.password").trim());
		Assert.assertEquals(bad, 0, "History mismatch hai, dekho downloads folder ki validation_mismatches_history.<datetime>.csv");
	}

	
	
	
	
}
