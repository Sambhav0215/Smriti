package com.smriti.qa.testcases;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import com.smriti.qa.basepage.BasePage;
import com.smriti.qa.pages.HomePage;
import com.smriti.qa.pages.LoginPage;

public class LoginPageTest extends BasePage{
	
	LoginPage lp;
	HomePage hp;
	
	public LoginPageTest() {
		super();
	}
	
	@BeforeMethod
	public void setup() {
		initialization();
		lp= new LoginPage();
	}
	
	@Test(priority = 1)
	public void validateTitle() {
		String title = lp.validateLoginPageTitle();
		Assert.assertEquals(title,"smriti-3-0");
	}
	
	
	@Test(priority = 2)
	public void validateSuccessfullInternalUserLogin() {
		hp = lp.loginViaInternalUser();
	}
	
	
	@AfterMethod
	public void tearDown() {
		driver.quit();
	}

}
