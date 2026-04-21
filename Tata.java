package TestScripts;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class Tata {

	public static void main(String[] args) throws InterruptedException {
		WebDriver driver = new ChromeDriver();
		driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(20));
		driver.manage().window().maximize();
		WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(40));

		driver.get("https://jobs.thecignagroup.com/us/en/search-results");

		try {
			WebElement allow = wait.until(ExpectedConditions
					.elementToBeClickable(By.xpath("//button[normalize-space()='Allow']")));
			allow.click();
		} catch (Exception ignored) {
			// Cookie pop-up may not be present every time.
		}
		
		Thread.sleep(10000);
		
		try {
			WebElement closeChat = wait.until(ExpectedConditions.elementToBeClickable(
					By.xpath("//button[@id='PhenomChatbotWindowHeaderCloseButton']")));
			closeChat.click();
		} catch (Exception ignored) {
			// Chatbot close button may not be present every time.
		}

		WebElement sortDropdown = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("sortselect")));
		Select select = new Select(sortDropdown);
		try {
			select.selectByVisibleText("Most Recent");
		} catch (Exception e) {
			select.selectByVisibleText("Most recent");
		}
		wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("div.ph-facets-v1-view1-theme1")));

		selectFacetOption(driver, wait, "Job Category", "Technology");
		selectFacetOption(driver, wait, "State/Province", "Andhra Pradesh");
		selectFacetOption(driver, wait, "City", "Hyderabad");

		Thread.sleep(5000);

		List<WebElement> jobTitles = wait.until(ExpectedConditions
				.numberOfElementsToBeMoreThan(By.xpath("//div[contains(@class, 'job-title')]"), 0));
		List<String> matchedJobTitles = new ArrayList<>();
		List<String> matchedJobDescriptions = new ArrayList<>();
		List<String> matchedJobPostedDates = new ArrayList<>();
		List<String> matchedJobUrls = new ArrayList<>();

		System.out.println("Jobs posted today for Technology | Most Recent | Andhra Pradesh | Hyderabad");
		System.out.println("Today's date: " + LocalDate.now());
		System.out.println("==================================================");

		for (int i = 0; i < jobTitles.size(); i++) {
			WebElement title = jobTitles.get(i);
			String jobTitle = title.getText().trim();
			String description = "Description not found";
			String postedDateText = "";

			try {
				WebElement postedDateElement = title.findElement(By.xpath(
						"./ancestor::li[1]//*[contains(@class,'date') or contains(@class,'posted') or contains(text(),'Posted')][1]"));
				postedDateText = postedDateElement.getText().trim();
			} catch (Exception ignored) {
				try {
					WebElement fallbackPostedDateElement = title.findElement(By.xpath(
							"./ancestor::div[contains(@class,'list') or contains(@class,'job')][1]//*[contains(@class,'date') or contains(@class,'posted') or contains(text(),'Posted')][1]"));
					postedDateText = fallbackPostedDateElement.getText().trim();
				} catch (Exception ignoredAgain) {
				}
			}

			try {
				WebElement descriptionElement = title.findElement(By.xpath(
						"./ancestor::li[1]//*[contains(@class,'description') or contains(@class,'job-description')][1]"));
				if (!descriptionElement.getText().trim().isEmpty()) {
					description = descriptionElement.getText().trim();
				}
			} catch (Exception ignored) {
				// Fallback locator when result card DOM structure differs.
				try {
					WebElement fallbackDescription = title.findElement(By.xpath(
							"./ancestor::div[contains(@class,'list') or contains(@class,'job')][1]//*[contains(@class,'description')][1]"));
					if (!fallbackDescription.getText().trim().isEmpty()) {
						description = fallbackDescription.getText().trim();
					}
				} catch (Exception ignoredAgain) {
				}
			}

			String jobUrl = "";
			try {
				WebElement jobLink = title.findElement(By.xpath("./ancestor::li[1]//a[contains(@href,'/job/')][1]"));
				jobUrl = jobLink.getAttribute("href");
			} catch (Exception ignored) {
				try {
					WebElement fallbackJobLink = title.findElement(
							By.xpath("./ancestor::div[contains(@class,'job') or contains(@class,'list')][1]//a[contains(@href,'/job/')][1]"));
					jobUrl = fallbackJobLink.getAttribute("href");
				} catch (Exception ignoredAgain) {
				}
			}

			// if (!isTodayPostedDate(postedDateText)) {
			// 	continue;
			// }

			matchedJobTitles.add(jobTitle);
			matchedJobDescriptions.add(description);
			matchedJobPostedDates.add(postedDateText.isEmpty() ? "Not found on card" : postedDateText);
			matchedJobUrls.add(jobUrl);
		}

		if (matchedJobTitles.isEmpty()) {
			System.out.println("No jobs found with Posted Date equal to today's date.");
			return;
		}

		String mainWindow = driver.getWindowHandle();

		for (int i = 0; i < matchedJobTitles.size(); i++) {
			String jobTitle = matchedJobTitles.get(i);
			String description = matchedJobDescriptions.get(i);
			String postedDateText = matchedJobPostedDates.get(i);
			String jobUrl = matchedJobUrls.get(i);

			String responsibilities = "Not found";
			String requiredSkills = "Not found";
			String requiredExperience = "Not found";
			String education = "Not found";
			String toolsAndTechnologies = "Not found";
			String jobId = "Not found";
			String llmPayload = "";

			if (!jobUrl.isBlank()) {
				((JavascriptExecutor) driver).executeScript("window.open(arguments[0], '_blank');", jobUrl);
				Set<String> allWindows = driver.getWindowHandles();
				for (String window : allWindows) {
					if (!window.equals(mainWindow)) {
						driver.switchTo().window(window);
						break;
					}
				}

				WebDriverWait jobWait = new WebDriverWait(driver, Duration.ofSeconds(40));
				jobWait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));

				jobId = extractJobId(driver);
				String pageSource = driver.getPageSource();

				responsibilities = extractBlock(pageSource, "Responsibilities", "Qualifications");
				requiredSkills = extractBlock(pageSource, "Skills", "Equal Opportunity Statement");
				requiredExperience = extractExperience(pageSource);
				education = extractEducation(pageSource);
				toolsAndTechnologies = extractMlSkills(pageSource);
				llmPayload = buildLlmPayload(jobId, jobTitle, postedDateText, description, responsibilities, requiredSkills,
						requiredExperience, education, toolsAndTechnologies, jobUrl);

				driver.close();
				driver.switchTo().window(mainWindow);
			}

			System.out.println((i + 1) + ". " + jobTitle);
			System.out.println("   JobId: " + jobId);
			System.out.println("   Posted Date: " + postedDateText);
			System.out.println("   Description: " + description);
			System.out.println("   Responsibilities: " + responsibilities);
			System.out.println("   Required Skills: " + requiredSkills);
			System.out.println("   Required Experience: " + requiredExperience);
			System.out.println("   Education: " + education);
			System.out.println("   Tools/Technologies: " + toolsAndTechnologies);
			if (!llmPayload.isBlank()) {
				System.out.println("   LLM_INPUT_START");
				System.out.println(llmPayload);
				System.out.println("   LLM_INPUT_END");
			}
			System.out.println("--------------------------------------------------");
		}

		// driver.quit();
	}

	private static void selectFacetOption(WebDriver driver, WebDriverWait wait, String facetName, String optionText) {
		By accordion = By.xpath("//span/button[@aria-label='" + facetName + "']");
		By optionInput = By.xpath("//input[@data-ph-at-text='" + optionText + "']");
		By optionLabel = By.xpath("//input[@data-ph-at-text='" + optionText + "']/ancestor::label[1]");

		WebElement accordionElement = wait.until(ExpectedConditions.presenceOfElementLocated(accordion));
		((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", accordionElement);
		try {
			wait.until(ExpectedConditions.elementToBeClickable(accordionElement)).click();
		} catch (Exception e) {
			((JavascriptExecutor) driver).executeScript("arguments[0].click();", accordionElement);
		}

		WebElement input = wait.until(ExpectedConditions.presenceOfElementLocated(optionInput));
		((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", input);
		try {
			wait.until(ExpectedConditions.elementToBeClickable(optionLabel)).click();
		} catch (Exception e) {
			((JavascriptExecutor) driver).executeScript("arguments[0].click();", input);
		}
	}

	private static String extractBlock(String source, String startKey, String endKey) {
		if (source == null || source.isBlank()) {
			return "Not found";
		}

		Pattern pattern = Pattern.compile(startKey + "\\s*:?(.+?)" + endKey, Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
		Matcher matcher = pattern.matcher(source);
		if (!matcher.find()) {
			return "Not found";
		}

		String raw = matcher.group(1);
		String cleaned = normalizeText(raw);
		return cleaned.isBlank() ? "Not found" : cleaned;
	}

	private static String extractExperience(String source) {
		if (source == null || source.isBlank()) {
			return "Not found";
		}

		Matcher range = Pattern.compile("(\\d+\\s*-\\s*\\d+\\s+years of experience)", Pattern.CASE_INSENSITIVE)
				.matcher(source);
		if (range.find()) {
			return normalizeText(range.group(1));
		}

		Matcher generic = Pattern.compile("(\\d+\\+?\\s+years?\\s+of\\s+experience)", Pattern.CASE_INSENSITIVE)
				.matcher(source);
		if (generic.find()) {
			return normalizeText(generic.group(1));
		}

		return "Not found";
	}

	private static String extractEducation(String source) {
		if (source == null || source.isBlank()) {
			return "Not found";
		}

		Matcher matcher = Pattern.compile("(Bachelor[^.<]{0,160}(required|preferred)\\.?)+", Pattern.CASE_INSENSITIVE)
				.matcher(source);
		if (matcher.find()) {
			return normalizeText(matcher.group());
		}

		return "Not found";
	}

	private static String extractMlSkills(String source) {
		if (source == null || source.isBlank()) {
			return "Not found";
		}

		Matcher matcher = Pattern.compile("\"ml_skills\"\\s*:\\s*\\[(.*?)\\]", Pattern.CASE_INSENSITIVE | Pattern.DOTALL)
				.matcher(source);
		if (!matcher.find()) {
			return "Not found";
		}

		String[] parts = matcher.group(1).split(",");
		LinkedHashSet<String> skills = new LinkedHashSet<>();
		for (String part : parts) {
			String skill = normalizeText(part.replace("\"", "").trim());
			if (!skill.isBlank()) {
				skills.add(skill);
			}
		}

		return skills.isEmpty() ? "Not found" : String.join(", ", skills);
	}

	private static String buildLlmPayload(String jobId, String jobTitle, String postedDate, String description,
			String responsibilities, String requiredSkills, String requiredExperience, String education,
			String toolsAndTechnologies, String jobUrl) {
		StringBuilder sb = new StringBuilder();
		sb.append("{\n");
		sb.append("  \"job_id\": \"").append(escapeJson(jobId)).append("\",\n");
		sb.append("  \"job_title\": \"").append(escapeJson(jobTitle)).append("\",\n");
		sb.append("  \"posted_date\": \"").append(escapeJson(postedDate)).append("\",\n");
		sb.append("  \"job_url\": \"").append(escapeJson(jobUrl)).append("\",\n");
		sb.append("  \"description\": \"").append(escapeJson(description)).append("\",\n");
		sb.append("  \"responsibilities_raw\": \"").append(escapeJson(responsibilities)).append("\",\n");
		sb.append("  \"required_skills_raw\": \"").append(escapeJson(requiredSkills)).append("\",\n");
		sb.append("  \"required_experience\": \"").append(escapeJson(requiredExperience)).append("\",\n");
		sb.append("  \"education\": \"").append(escapeJson(education)).append("\",\n");
		sb.append("  \"tools_technologies\": \"").append(escapeJson(toolsAndTechnologies)).append("\"\n");
		sb.append("}");
		return sb.toString();
	}

	private static String normalizeText(String value) {
		if (value == null) {
			return "";
		}

		String cleaned = value.replaceAll("\\\\u00A0", " ").replaceAll("&nbsp;", " ").replaceAll("&amp;", "&")
				.replaceAll("&lt;", "<").replaceAll("&gt;", ">").replaceAll("<[^>]+>", " ")
				.replaceAll("\\\\[rn]", " ").replaceAll("\\\\\"", "\"").replaceAll("\\s+", " ").trim();
		return cleaned;
	}

	private static String escapeJson(String value) {
		if (value == null) {
			return "";
		}
		return value.replace("\\", "\\\\").replace("\"", "\\\"");
	}

	private static String extractJobId(WebDriver driver) {
		try {
			WebElement ogUrl = driver.findElement(By.xpath("//meta[@property='og:url']"));
			String url = ogUrl.getAttribute("content");
			Matcher matcher = Pattern.compile("/job/(\\d+)/").matcher(url);
			if (matcher.find()) {
				return matcher.group(1);
			}
		} catch (Exception ignored) {
		}

		try {
			Matcher matcher = Pattern.compile("/job/(\\d+)/").matcher(driver.getCurrentUrl());
			if (matcher.find()) {
				return matcher.group(1);
			}
		} catch (Exception ignored) {
		}

		return "Not found";
	}

	private static boolean isTodayPostedDate(String postedDateText) {
		if (postedDateText == null || postedDateText.isBlank()) {
			return false;
		}

		LocalDate today = LocalDate.now();
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy");

		try {
			LocalDate postedDate = LocalDate.parse(postedDateText.replaceAll("[^0-9/]", ""), formatter);
			return postedDate.equals(today);
		} catch (Exception e) {
			return false;
		}
	}
	


}
