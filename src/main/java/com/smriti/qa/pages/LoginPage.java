package com.smriti.qa.pages;

import java.time.Duration;

import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.smriti.qa.basepage.BasePage;

public class LoginPage extends BasePage{

	public LoginPage() {
		PageFactory.initElements(driver,this);
	}
	
	
	@FindBy(xpath = "//*[@id=\"root\"]/div/div[1]/div/button")
	private WebElement internalClsBtn;
	
	@FindBy(xpath = "//input[@id='employee_id']")
	private WebElement employeeIdField;
	
	@FindBy(xpath = "//input[@id='password']")
	private WebElement passwordField;
	
	@FindBy(xpath = "//button[@type='submit']")
	private WebElement clsSignUpBtn;
	
	@FindBy(xpath = "//p[contains(text(),'Select Project')]")
	private WebElement organizationSelectCard;
	
	@FindBy(xpath = "//div[@class='org-card-info']/p[@class='org-card-meta' and contains(text(),'DVVNL10')]")
	private WebElement dvvnl10_project;

	@FindBy(xpath = "//div[@class='org-card-info']/p[@class='org-card-meta' and contains(text(),'PVVNL10')]")
	private WebElement pvvnl10_project;
	
	@FindBy(xpath= "//button[contains(text(),'Continue')]")
	private WebElement continueOrganizationBtn;
	
	@FindBy(xpath = "//*[@id=\"root\"]/div/div[1]/div/div[4]/p[1]")
	private WebElement activeSessionLettering;
	
	@FindBy (xpath= "//button[contains(text(),'Continue Anyway')]")
	private WebElement activeSessionContinueBtn;
	
	
	public String validateLoginPageTitle() {
		return driver.getTitle();	
	}
	
	public HomePage loginViaInternalUser() {
		internalClsBtn.click();
		employeeIdField.sendKeys(prop.getProperty("username"));
		passwordField.sendKeys(prop.getProperty("password"));
		clsSignUpBtn.click();
		
		if(activeSessionLettering.isDisplayed()) {
			activeSessionContinueBtn.click();
		}
		
		if(organizationSelectCard.isDisplayed()) {
			if(prop.getProperty("project_name").equals("PVVNL10")) {
				WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
				wait.until(ExpectedConditions.elementToBeClickable(pvvnl10_project)).click();
				continueOrganizationBtn.click();	
			}
			else if(prop.getProperty("project_name").equals("DVVNL10")){
				WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
				wait.until(ExpectedConditions.elementToBeClickable(dvvnl10_project)).click();
				continueOrganizationBtn.click();	
			}
			else {
				throw new RuntimeException("Organization not Found any  with name "+prop.getProperty("project_name"));
			}
		}
		
		return new HomePage();
	}
	
}
