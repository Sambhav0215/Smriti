package com.smriti.qa.pages;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashSet;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import com.smriti.qa.basepage.BasePage;

public class FileUploadStatusPage extends BasePage{
	
	public FileUploadStatusPage() {
		PageFactory.initElements(driver, this);
	}
	
	@FindBy(xpath="//h1")
	private WebElement heading;
	
	@FindBy(xpath="//*[@id=\"root\"]/div/div/div/div/div[3]/div")
	private WebElement fileUploadMainBox;
	
	@FindBy(xpath="//label[contains(text(),'Month')]")
	private WebElement month;
	
	@FindBy(xpath="//select[@id='fus-month']")
	private WebElement monthPicker;
	
	@FindBy(xpath="//label[contains(text(),'Year')]")
	private WebElement year;
	
	@FindBy(xpath="//select[@id='fus-year']")
	private WebElement yearPicker;
	
	@FindBy(xpath="//button[contains(text(),'Download')]")
	private WebElement curMonthDownloadBtn;
	
	@FindBy(xpath=" //button[contains(text(),'History Based Download')]")
	private WebElement historyBasedDownloadBtn;
	
	@FindBy(xpath = "//div[contains(@class,'bg-orange-50') and contains(.,'Preparing the file')]")
	private WebElement loader;
	
	@FindBy(xpath = "//section[@aria-label='Notifications alt+T']//li")
	private WebElement DownloadBreadcrumb;
	
	
	
	public String validateHeading() {
		return heading.getText();
	}
	
	public boolean validateFileUploadBox() {
		return fileUploadMainBox.isDisplayed();
	}
	
	public boolean validateMonthField() {
		return month.isDisplayed();
	}
	
	public boolean validateMonthPickerField() {
		return monthPicker.isDisplayed();
	}
	
	public boolean validateYearField() {
		return year.isDisplayed();
	}
	
	public boolean validateMyYearPickerField() {
		return yearPicker.isDisplayed();
	}
	
	public boolean ValidateCurDownloadBtn() {
		return curMonthDownloadBtn.isDisplayed();
	}
	
	
	public boolean ValidateHistoryBaedDownloadBtn() {
		return historyBasedDownloadBtn.isDisplayed();
	}
	
	public boolean validateCurDownloadBtnWorking() throws TimeoutException {
	    try {
	        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
	        wait.until(ExpectedConditions.elementToBeClickable(curMonthDownloadBtn));
	        return true;
	    } catch (NoSuchElementException e) {
	        return false;
	    }
	}
	
	public boolean validateHistoryBasedDownloadBtnWorking() throws TimeoutException {
		try {
			WebDriverWait wait  = new WebDriverWait(driver,Duration.ofSeconds(10));
			wait.until(ExpectedConditions.elementToBeClickable(historyBasedDownloadBtn));
			return true;
		}
		catch (NoSuchElementException e) {
			return false;
		}
	}
	

	public File validateCurFileDownload(String month, String year) {
		return downloadReport(curMonthDownloadBtn, month, year);
	}

	public File validateHistoryFileDownload(String month, String year) {
		return downloadReport(historyBasedDownloadBtn, month, year);
	}

	// Dono buttons (Download / History Based Download) ka same flow: month-year chuno, click, file Downloads se project ke downloads folder me copy
	private File downloadReport(WebElement downloadBtn, String month, String year) {

		Select choosenMonth = new Select(monthPicker);
		choosenMonth.selectByValue(month);

		Select choosenYear = new Select(yearPicker);
		choosenYear.selectByValue(year);

		File dir = new File(System.getProperty("user.home") + "\\Downloads");
		Set<String> before = new HashSet<>(Arrays.asList(dir.list()));

		downloadBtn.click();

		
		WebDriverWait wait = new  WebDriverWait(driver, Duration.ofSeconds(120));
		wait.until(ExpectedConditions.visibilityOf(loader));
		wait.until(ExpectedConditions.invisibilityOf(loader));
//		wait.until(ExpectedConditions.visibilityOf(DownloadBreadcrumb));
		


		File latest = wait.until(d -> {
		    File[] f = dir.listFiles((x, n) -> !before.contains(n)
		            && !n.endsWith(".crdownload") && !n.endsWith(".tmp"));
		    return (f != null && f.length > 0) ? f[0] : null;
		});
		
		Path dest = Paths.get(System.getProperty("user.dir"), "downloads", latest.getName());
		try {
		    Files.createDirectories(dest.getParent());
		    Files.copy(latest.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException e) {
		    throw new RuntimeException("File copy nahi hui", e);
		}
		return dest.toFile();
	}
				
	}
	
















