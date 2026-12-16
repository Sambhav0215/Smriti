package com.smriti.qa.pages;
import java.time.Duration;

import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.smriti.qa.basepage.BasePage;

public class HomePage extends BasePage{
	
	
	public HomePage() {
		PageFactory.initElements(driver, this);
	}
	
	@FindBy(xpath="//span[contains(text(),'SANSKAR TIROLE')]")
	private WebElement username;
	
	@FindBy(xpath="//span[contains(text(),'Tester')]")
	private WebElement designation;
	
	@FindBy(xpath="//nav/a[@title='File Upload Status']")
	private WebElement fileUploadNavBar;
	
	public String checkUserName() {
		return username.getText();
	}
	
	public String checkDesignation() {
		return designation.getText();
	}
	
	public FileUploadStatusPage validateFileUploadStatusPage() {
		WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
		wait.until(ExpectedConditions.elementToBeClickable(fileUploadNavBar)).click();
		return new FileUploadStatusPage();
	}
	
}
