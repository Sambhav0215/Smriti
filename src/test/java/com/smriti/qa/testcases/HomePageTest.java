package com.smriti.qa.testcases;

import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import com.smriti.qa.basepage.BasePage;
import com.smriti.qa.pages.HomePage;
import com.smriti.qa.pages.LoginPage;

public class HomePageTest extends BasePage {
	
	LoginPage lp;
	HomePage hp;
	
	public HomePageTest() {
		super();
		
	}
	
	@BeforeMethod
	public void setup() {

		initialization();
		lp = new LoginPage();
		hp = lp.loginViaInternalUser();
	}
	
	@Test(priority=1)
	public void valitdateUsername() {
		String name = hp.checkUserName();
		Assert.assertEquals(prop.getProperty("user"), name);
	}
	
	@Test(priority=2,enabled=false)
	public void valitdateDesignation() {
		String designation = hp.checkDesignation();
		Assert.assertEquals(prop.getProperty("designation"), designation);
	}
	
	@AfterMethod
	public void tearDown() {
		driver.quit();
	}
	

}
