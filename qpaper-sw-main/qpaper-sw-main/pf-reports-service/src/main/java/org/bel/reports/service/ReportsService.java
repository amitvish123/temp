package org.bel.reports.service;

import java.io.InputStream;
import java.lang.reflect.AnnotatedType;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import jakarta.annotation.PostConstruct;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import org.bel.reports.config.CustomException;
import org.bel.reports.dto.*;
import org.bel.reports.entity.ExamData;
import org.bel.reports.entity.ExpertReview;
import org.bel.reports.entity.PfUser;
import org.bel.reports.repo.ExamDataRepository;
import org.bel.reports.repo.ExpertReviewRepository;
import org.bel.reports.repo.ContestRepo;
import org.bel.reports.repo.PfUserRepository;


import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;
import org.bel.reports.entity.*;
import org.bel.reports.repo.*;
import org.bel.reports.util.ConfigLoader;

import org.bel.reports.util.QueryProcessUtil;
import org.hibernate.engine.spi.Resolution;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.jayway.jsonpath.JsonPath;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;


import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.ListObjectsArgs;
import io.minio.Result;
import io.minio.messages.Item;

import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;

import com.lowagie.text.Document;
import com.lowagie.text.Image;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfWriter;
import java.io.File;
import java.io.FileOutputStream;
import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.io.IOUtils;


@Service
@Slf4j
public class ReportsService {

	@Autowired
	private ConfigLoader configLoader;

	@Autowired
	private QueryProcessUtil queryProcessUtil;

	@Autowired
	private DatabaseService databaseService;

	@Autowired
	private MasterQuestionRepository masterQuestionRepository;

	@Autowired
	private SubjectRepository subjectRepository;

	@Autowired
	private ResolutionRepo resolutionRepo;

	@Autowired
	private ContestReportRepo contestRepository;

	@Autowired
	private ExamDataRepository examDataRepository;

	@Autowired
	private ExpertReviewRepository expertReviewRepository;

	@Autowired
	private ContestRepo contestRepo;

	@Autowired
	private PfUserRepository pfUserRepository;

	@Autowired
	private FinalSubmissionRepo finalSubmissionRepo;

	@Autowired
	private ContestFileRepo contestFileRepo;

	@Value("${data.default.fromDate}")
	private String fromDate;

	@Value("${data.default.toDate}")
	private String toDate;

	private JasperReport endorsementSubreport;

	@Autowired
	private ExamObjectionRepository repository;

	@Autowired
	private MinioClient minioClient;

	@Value("${minio.bucket.name}")
	private String qpaperBucket;

	public Map<String, Object> getScreenConfig(String id) {
		try {
			// Get the screenConfig data from ConfigLoader
			Map<String, Object> screenConfig = configLoader.getScreenConfig();

			// If the ID is provided, filter using JsonPath
			if (id != null && !id.equals("all")) {
				String expression = "$.reports[?(@.id == '" + id + "')]";
				List<Object> filteredData = JsonPath.read(screenConfig, expression);

				// Wrap the filtered data in a response structure
				Map<String, Object> response = new HashMap<>();
				response.put("reports", filteredData);
				return response;
			}

			// If no ID or "all" is specified, return the full data
			return screenConfig;

		} catch (Exception e) {
			throw new RuntimeException("Failed to fetch ScreenConfig: " + e.getMessage(), e);
		}
	}

	public Map<String, Object> getData(Map<String, Object> requestBody, String id) {

		// Load and parse chart API config
		Map<String, Object> configData = configLoader.getChartApiConfig();

		// Get data for specific ID using JsonPath
		Map<String, Object> chartData;
		Map<String, Object> queries;
		try {
			chartData = JsonPath.read(configData, "$." + id);
			queries = JsonPath.read(configData, "$." + id + ".queries[0]");
		} catch (com.jayway.jsonpath.PathNotFoundException e) {
			throw new RuntimeException("Invalid report ID or missing query config: " + id);
		}

		// Handle default date range if not provided
		if (requestBody == null) {
			requestBody = new HashMap<>();
		}
		requestBody.putIfAbsent("fromDate", fromDate);
		requestBody.putIfAbsent("toDate", toDate);

		// Process main query
		String mainQuery = queryProcessUtil.processQuery(
				queries.get("aggrQuery").toString(),
				queries,
				requestBody
		);

		// Execute query asynchronously
		CompletableFuture<List<Map<String, Object>>> mainQueryFuture =
				CompletableFuture.supplyAsync(() -> databaseService.executeQuery(mainQuery));

		// Wait for query results
		List<Map<String, Object>> mainData = mainQueryFuture.join();

		// Prepare response
		Map<String, Object> response = new HashMap<>(chartData);
		response.put("data", mainData);

		// Remove unnecessary keys
		response.remove("queries");
		response.remove("aggregationPaths");

		return response;
	}

	public byte[] generateObjectionsReportwithoutAttachements(
			LocalDateTime startDate,
			LocalDateTime endDate,
			String examIdentifier,
			String subject,
			String selectionType,
			Integer singleQuestionNum,
			List<Integer> questionNums) throws Exception {

		Timestamp start = Timestamp.valueOf(startDate);
		Timestamp end = Timestamp.valueOf(endDate);

		List<Integer> finalQuestionNums = null;
		List<String> finalQuestionNums2 = null;
		ExamData examData = examDataRepository.findByExamIdentifier(examIdentifier)
				.orElseThrow(() -> new IllegalArgumentException(
						"No exam found for identifier: " + examIdentifier));

		Subject subjectTable = subjectRepository.findByExamDataIdAndName(examData.getId(), subject)
				.orElseThrow(() -> new IllegalArgumentException(
						"No subject found: " + subject));

		if ("SINGLE".equalsIgnoreCase(selectionType)) {

			if (singleQuestionNum == null) {
				throw new IllegalArgumentException("Question number required for SINGLE selection");
			}

			String masterCode = repository.findMasterQnCodeFromSetA(
					examIdentifier,
					subjectTable.getId(),
					singleQuestionNum
			);

			if (masterCode == null) {
				throw new IllegalArgumentException("Invalid Question Number (Set A): " + singleQuestionNum);
			}

			// Store master code instead of question number
			List<String> masterCodes = List.of(masterCode);
			finalQuestionNums2  = masterCodes;

		} else if ("MULTIPLE".equalsIgnoreCase(selectionType)) {

			if (questionNums == null || questionNums.isEmpty()) {
				throw new IllegalArgumentException("Question numbers required for MULTIPLE selection");
			}

			List<String> masterCodes = questionNums.stream()
					.map(qn -> {
						String masterCode = repository.findMasterQnCodeFromSetA(
								examIdentifier,
								subjectTable.getId(),
								qn
						);

						if (masterCode == null) {
							throw new IllegalArgumentException("Invalid Question Number (Set A): " + qn);
						}

						return masterCode;
					})
					.toList();

			finalQuestionNums2 = masterCodes;
		}
		List<ExamObjection> data =
				repository.findObjectionsWithFilter2(start, end, examIdentifier, subject, finalQuestionNums2);

		Map<String, Long> countMap = data.stream()
				.collect(Collectors.groupingBy(
						ExamObjection::getMasterQnCode,
						Collectors.counting()
				));
		// ---- Report Title Logic ----
		Map<String, Object> parameters = new HashMap<>();
		parameters.put("START_DATE", start);
		parameters.put("END_DATE", end);
		parameters.put("EXAM_NAME", examIdentifier);
		parameters.put("SUBJECT", subject);
		parameters.put("QN_COUNT_MAP", countMap);
		//Handling No Data case
		if ("SINGLE".equalsIgnoreCase(selectionType)) {
			parameters.put("REPORT_TITLE", "Exam Objections Report - Question " + singleQuestionNum);
			parameters.put("QUESTION_FILTER", "Question Number: " + singleQuestionNum);
		} else if ("MULTIPLE".equalsIgnoreCase(selectionType)) {
			parameters.put("REPORT_TITLE", "Exam Objections Report - Selected Questions");
			parameters.put("QUESTION_FILTER", "Questions: " + questionNums);
		} else {
			parameters.put("REPORT_TITLE", "Exam Objections Report - All Questions");
			parameters.put("QUESTION_FILTER", "All Questions");
		}
		String noDataMessage;
		if ("SINGLE".equalsIgnoreCase(selectionType)) {
			noDataMessage = "No objections were submitted for Question Number: " + singleQuestionNum;
		} else if ("MULTIPLE".equalsIgnoreCase(selectionType)) {
			noDataMessage = "No objections were submitted for Questions: " + questionNums;
		} else {
			noDataMessage = "No objections found for the selected criteria.";
		}
		parameters.put("NO_DATA_MESSAGE", noDataMessage);

		// Load .jrxml file and compile it
		InputStream jrxmlStream = getClass()
				.getResourceAsStream("/reports/exam_objections_report_studio.jrxml");

		if (jrxmlStream == null) {
			throw new RuntimeException("JRXML file not found in resources/reports/");
		}

		// Compile .jrxml to JasperReport
		JasperReport jasperReport = JasperCompileManager.compileReport(jrxmlStream);
		// Data source
		JRBeanCollectionDataSource dataSource = new JRBeanCollectionDataSource(data);
		// Fill the report
		JasperPrint jasperPrint = JasperFillManager.fillReport(
				jasperReport, parameters, dataSource
		);
		// Export to PDF
		return JasperExportManager.exportReportToPdf(jasperPrint);
	}


	public byte[] generateAnswerKeyReport(
			String examIdentifier,
			String subjectName,
			float maxMarks) throws Exception {

		int totalQuestions;
		float marksPerQuestions;
		int noOfQuestionsDropped = 0;
		ArrayList<Integer> dropA = new ArrayList<>();
		ArrayList<Integer> dropB = new ArrayList<>();
		ArrayList<Integer> dropC = new ArrayList<>();
		ArrayList<Integer> dropD = new ArrayList<>();
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("EEE MMM dd HH:mm:ss zzz yyyy");
		String generatedAt = ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).format(formatter);
		ExamData examData = examDataRepository.findByExamIdentifier(examIdentifier)
				.orElseThrow(() -> new IllegalArgumentException(
						"No exam found with identifier: " + examIdentifier));
		String examYear = examData.getExamYear();
		String examDateFormatted = examData.getExamDate() != null
				? examData.getExamDate().format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
				: "N/A";
		Long subjectId = null;
		if (subjectName != null && !subjectName.isBlank()) {
			subjectId = subjectRepository.findByExamIdentifierAndSubjectName(examIdentifier, subjectName)
					.map(Subject::getId)
					.orElseThrow(() -> new IllegalArgumentException(
							"No subject found with name: " + subjectName + " for exam: " + examIdentifier));
		}
		log.info("subject Id is ,{}", subjectId);

		// ── 1. Fetch questions ───────────────────────────────────────────────
		List<MasterQuestion> questions = (subjectId != null)
				? masterQuestionRepository.findByExamIdentifierAndSubjectId(examIdentifier, subjectId)
				: masterQuestionRepository.findByExamIdentifier(examIdentifier);

		if (questions.isEmpty()) {
			throw new IllegalArgumentException(
					"No questions found for examIdentifier=" + examIdentifier
							+ (subjectId != null ? ", subjectId=" + subjectId : ""));
		}
		totalQuestions = questions.size();
		marksPerQuestions = maxMarks / totalQuestions;

		// ── 2. Compile BOTH reports fresh (no stale cache) ───────────────────  ✅ CHANGED
		InputStream jrxmlStream = getClass()
				.getResourceAsStream("/reports/answer_key_series_report.jrxml");
		if (jrxmlStream == null)
			throw new RuntimeException("answer_key_series_report.jrxml not found in resources/reports/");
		JasperReport jasperReport = JasperCompileManager.compileReport(jrxmlStream);

		InputStream endorsementStream = getClass()
				.getResourceAsStream("/reports/endorsement_subreport.jrxml");
		if (endorsementStream == null)
			throw new RuntimeException("endorsement_subreport.jrxml not found in resources/reports/");
		JasperReport compiledEndorsement = JasperCompileManager.compileReport(endorsementStream);  // ✅ NEW

		// ── 3. Build per-series sorted maps: qNo -> keyAnswer ────────────────
		TreeMap<Integer, String> seriesA = new TreeMap<>();
		TreeMap<Integer, String> seriesB = new TreeMap<>();
		TreeMap<Integer, String> seriesC = new TreeMap<>();
		TreeMap<Integer, String> seriesD = new TreeMap<>();

		for (MasterQuestion q : questions) {
			String key = q.getKeyAnswer();
			String status = q.getRecommendedDecision();
			if (key != null && (key.equalsIgnoreCase("x") || key.equalsIgnoreCase("DROP"))) {
				noOfQuestionsDropped += 1;
				log.info("No of questions dropped: {}", noOfQuestionsDropped);
			}
			if ("CHANGE_KEY".equals(status) || "DROP".equals(status)) {
				if (status.equals("CHANGE_KEY")) {
					key = q.getRecommendedOption();
					log.info("Solved is solved, {}", key);
				}
//				if (status.equals("DROP")) {
//					if (q.getSetANo() != null) dropA.add(q.getSetANo());
//					if (q.getSetBNo() != null) dropB.add(q.getSetBNo());
//					if (q.getSetCNo() != null) dropC.add(q.getSetCNo());
//					if (q.getSetDNo() != null) dropD.add(q.getSetDNo());
////					maxMarks = maxMarks - marksPerQuestions;
//					noOfQuestionsDropped += 1;
////					continue;
//				}
			}
			if (q.getSetANo() != null) seriesA.put(q.getSetANo(), key);
			if (q.getSetBNo() != null) seriesB.put(q.getSetBNo(), key);
			if (q.getSetCNo() != null) seriesC.put(q.getSetCNo(), key);
			if (q.getSetDNo() != null) seriesD.put(q.getSetDNo(), key);
		}

		// ── 4. Base parameters shared across all series ──────────────────────
		Map<String, Object> baseParams = new HashMap<>();
		baseParams.put("EXAM_IDENTIFIER",        examIdentifier);
		baseParams.put("SUBJECT",                subjectName);
		baseParams.put("TOTAL_QUESTIONS",        totalQuestions);
		baseParams.put("MAX_MARKS", String.valueOf((int) maxMarks));
		baseParams.put("QUESTIONS_DROPPED",      noOfQuestionsDropped);
		baseParams.put("QUESTIONS_FOR_SCORING",  totalQuestions - noOfQuestionsDropped);
		baseParams.put("GENERATED_AT",           generatedAt);
		baseParams.put("EXAM_YEAR",  examYear);
		baseParams.put("EXAM_DATE",  examDateFormatted);
		// ── 5. Generate one JasperPrint per series ───────────────────────────
		List<JasperPrint> prints = new ArrayList<>();

		Map<String, TreeMap<Integer, String>> allSeries = new LinkedHashMap<>();
		allSeries.put("A", seriesA);
		allSeries.put("B", seriesB);
		allSeries.put("C", seriesC);
		allSeries.put("D", seriesD);

		for (Map.Entry<String, TreeMap<Integer, String>> entry : allSeries.entrySet()) {
			String label = entry.getKey();
			TreeMap<Integer, String> series = entry.getValue();

			if (series.isEmpty()) continue;

			int questionCount   = series.size();
			int maxRowsPerPage  = 25;
			int maxJrxmlColumns = 5;

			int numColumns = 1;
			for (int c = 1; c <= maxJrxmlColumns; c++) {
				int rowsNeeded = (int) Math.ceil((double) questionCount / c);
				if (rowsNeeded <= maxRowsPerPage) {
					numColumns = c;
					break;
				}
				if (c == maxJrxmlColumns) {
					numColumns = maxJrxmlColumns;
				}
			}

			List<Integer> qNos = new ArrayList<>(series.keySet());
			int rowsPerCol = (int) Math.ceil((double) questionCount / numColumns);
			List<List<Integer>> colData = new ArrayList<>();
			for (int c = 0; c < numColumns; c++) {
				int from = c * rowsPerCol;
				int to   = Math.min(from + rowsPerCol, questionCount);
				colData.add(from < questionCount ? qNos.subList(from, to) : Collections.emptyList());
			}

			List<AnswerKeyMultiColumnRow> rows = new ArrayList<>();
			for (int r = 0; r < rowsPerCol; r++) {
				Integer[] qNo = new Integer[5];
				String[]  key = new String[5];
				for (int c = 0; c < numColumns && c < 5; c++) {
					List<Integer> col = colData.get(c);
					if (r < col.size()) {
						qNo[c] = col.get(r);
						key[c] = series.get(qNo[c]);
					}
				}
				rows.add(new AnswerKeyMultiColumnRow(
						qNo[0], key[0],
						qNo[1], key[1],
						qNo[2], key[2],
						qNo[3], key[3],
						qNo[4], key[4]
				));
			}

			Map<String, Object> params = new HashMap<>(baseParams);
			params.put("SERIES_LABEL", label);
			params.put("NUM_COLUMNS",  numColumns);

			List<Integer> droppedForSeries = switch (label) {
				case "A" -> dropA;
				case "B" -> dropB;
				case "C" -> dropC;
				case "D" -> dropD;
				default  -> Collections.emptyList();
			};
			String droppedDisplay = droppedForSeries.isEmpty()
					? "None"
					: droppedForSeries.stream()
					.sorted()
					.map(String::valueOf)
					.collect(java.util.stream.Collectors.joining(", "));
			params.put("DROPPED_QUESTIONS_LIST", droppedDisplay);

			List<ExpertEndorsementRow> endorsementRows =
					buildEndorsementRows(examIdentifier, label, subjectId);
			log.info("Endorsed details, {}", endorsementRows);

			// ✅ REPLACE WITH THIS
			JRMapCollectionDataSource endorsementDs = new JRMapCollectionDataSource(
					endorsementRows.stream().map(row -> {
						Map<String, Object> map = new HashMap<>();
						map.put("qNoRange", row.getQNoRange());
						map.put("expert1",  row.getExpert1());
						map.put("expert2",  row.getExpert2());
						map.put("expert3",  row.getExpert3());
						map.put("expert4",  row.getExpert4());
						return map;
					}).collect(Collectors.toList())
			);
			params.put("ENDORSEMENT_SUBREPORT", compiledEndorsement);  // ✅ CHANGED (was endorsementSubreport)
			params.put("ENDORSEMENT_DATA",      endorsementDs);

			JRBeanCollectionDataSource ds    = new JRBeanCollectionDataSource(rows);
			JasperPrint                print = JasperFillManager.fillReport(jasperReport, params, ds);


			prints.add(print);
		}
		if (prints.isEmpty()) {
			throw new IllegalArgumentException("No series data available to generate report.");
		}

		// ── 6. Merge all JasperPrint pages into one PDF ──────────────────────
		JasperPrint master = prints.get(0);
		for (int i = 1; i < prints.size(); i++) {
			for (JRPrintPage page : prints.get(i).getPages()) {
				master.addPage(page);
			}
		}

		return JasperExportManager.exportReportToPdf(master);
	}

	String findStatus(String qMasterCode) {
		List <ResolutionDTO> resolutionRepoQuestions = resolutionRepo.findQuestionNoFromResolutions();

		return "not_found";
	}

	String findChangedAnswer(String masterQnCode) {
		String letter = "";
		List < Resolutions> resolutionRepoQuestions = resolutionRepo.findByMasterQnCode(masterQnCode);
		return resolutionRepoQuestions.getFirst().getApproverOption();
	}

	public ReportDataDTO getReportData(ReportRequestDTO request) {

		ExamData examData = examDataRepository.findByExamIdentifier(request.getExamIdentifier())
				.orElseThrow(() -> new IllegalArgumentException(
						"No exam found for identifier: " + request.getExamIdentifier()));

		Subject subject = subjectRepository.findByExamDataIdAndName(examData.getId(), request.getName())
				.orElseThrow(() -> new IllegalArgumentException(
						"No subject found: " + request.getName()));

		MasterQuestion question = masterQuestionRepository
				.findByExamIdentifierAndSubjectId(request.getExamIdentifier(), subject.getId())
				.stream()
				.filter(q -> request.getSetANo().equals(q.getSetANo()))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException(
						"No question found for setANo: " + request.getSetANo()));

		List<ExpertReview> expertReviews = expertReviewRepository
				.findByMasterQnCode(question.getMasterQnCode());

		Long totalRepresentations = contestRepo.countByMasterQnCode(question.getMasterQnCode());
		Long supportingDocuments = contestFileRepo
				.countUniqueFilesByMasterQnCode(question.getMasterQnCode());

		if (supportingDocuments == null) {
			supportingDocuments = 0L;
		}

		// =========================
		// FETCH RESOLUTION EARLY
		// =========================
		List<Resolutions> resolutions = resolutionRepo.findByMasterQnCode(question.getMasterQnCode());

		// =========================
		// CORRECT NO-REP LOGIC
		// =========================
		boolean hasExpertData = expertReviews.stream()
				.anyMatch(er -> er.getReviewText() != null && !er.getReviewText().isBlank());

		boolean hasApproverData = false;

		if (!resolutions.isEmpty()) {
			Resolutions res = resolutions.get(0);
			hasApproverData = res.getReviewText() != null && !res.getReviewText().isBlank();
		}

		boolean isNoRepresentationCase = totalRepresentations == 0;

		List<ExpertReviewDTO> expertReviewDTOs = new ArrayList<>();

		// =========================
		// 1. EXPERTS
		// =========================
		for (int i = 0; i < expertReviews.size(); i++) {
			ExpertReview er = expertReviews.get(i);

			ExpertReviewDTO dto = new ExpertReviewDTO();
			dto.setExpertNumber(i + 1);
			dto.setIsApproverRow(false);

			if (isNoRepresentationCase) {
				dto.setReviewText("");
				dto.setRecommendedOption(question.getKeyAnswer() != null ? question.getKeyAnswer() : "..........");
			} else {
				dto.setReviewText(er.getReviewText() != null ? er.getReviewText() : "..........");
				dto.setRecommendedOption(er.getRecommendedOption() != null ? er.getRecommendedOption() : "..........");
			}

			String expertName = er.getExpertName() != null ? er.getExpertName() : "..........";
			String organisation = "..........";

			if (er.getExpertIdentifier() != null) {
				Optional<PfUser> pfUser = pfUserRepository.findByUuid(UUID.fromString(er.getExpertIdentifier()));
				if (pfUser.isPresent()) {
					PfUser u = pfUser.get();
					String fn = u.getFirstName() != null ? u.getFirstName() : "";
					String ln = u.getLastName() != null ? u.getLastName() : "";
					String fullName = (fn + " " + ln).trim();
					if (!fullName.isEmpty()) expertName = fullName;
					if (u.getOrganisation() != null && !u.getOrganisation().isBlank())
						organisation = u.getOrganisation();
				}
			}

			dto.setExpertName(expertName);
			dto.setOrganisation(organisation);

			expertReviewDTOs.add(dto);
		}

		// =========================
		// 2. APPROVER
		// =========================
		if (!resolutions.isEmpty()) {
			Resolutions res = resolutions.get(0);

			boolean approverExists = res.getApproverIdentifier() != null;

			if (approverExists) {
				ExpertReviewDTO appDto = new ExpertReviewDTO();
				appDto.setIsApproverRow(true);

				if (isNoRepresentationCase) {
					appDto.setReviewText("");
					appDto.setRecommendedOption(question.getKeyAnswer() != null ? question.getKeyAnswer() : "..........");
				} else {
					appDto.setReviewText(res.getReviewText() != null ? res.getReviewText() : "..........");
					appDto.setRecommendedOption(res.getRecommendedOption() != null ? res.getRecommendedOption() : "..........");
				}

				if (res.getApproverIdentifier() != null) {
					Optional<PfUser> userOpt = pfUserRepository.findByUuid(UUID.fromString(res.getApproverIdentifier()));
					if (userOpt.isPresent()) {
						PfUser u = userOpt.get();
						String fn = u.getFirstName() != null ? u.getFirstName() : "";
						String ln = u.getLastName() != null ? u.getLastName() : "";
						String fullName = (fn + " " + ln).trim();
						appDto.setExpertName(fullName.isEmpty() ? ".........." : fullName);
						appDto.setOrganisation(u.getOrganisation() != null ? u.getOrganisation() : "..........");
					}
				}

				expertReviewDTOs.add(appDto);
			}
		}

		// =========================
		// 3. FINAL OUTPUT
		// =========================
		ReportDataDTO reportData = new ReportDataDTO();

		reportData.setMasterQnCode(question.getMasterQnCode());
		reportData.setExamName(examData.getExamName() != null ? examData.getExamName() : "..........");
		reportData.setExamIdentifier(request.getExamIdentifier());
		reportData.setPaper(request.getName() != null ? request.getName() : "..........");
		reportData.setExamDate(examData.getExamDate());
		reportData.setSetANo(question.getSetANo());
		reportData.setSetBNo(question.getSetBNo());
		reportData.setSetCNo(question.getSetCNo());
		reportData.setSetDNo(question.getSetDNo());
		reportData.setProvisionalAnswerKey(question.getKeyAnswer() != null ? question.getKeyAnswer() : "..........");
		reportData.setTotalRepresentations(totalRepresentations);
		reportData.setSupportingDocuments(supportingDocuments);
		reportData.setExpertReviews(expertReviewDTOs);

		// FINAL ANSWER (your original logic preserved)
		if (isNoRepresentationCase) {
			reportData.setFinalAnswerKey(question.getKeyAnswer() != null ? question.getKeyAnswer() : "..........");
			reportData.setFinalDecision("NO REPRESENTATION has been received against this Question/Provisional Answer Key. Accordingly, the final answer key for the question may be as under:");
		} else {
			reportData.setFinalAnswerKey(
					resolutions.stream()
							.map(Resolutions::getRecommendedOption)
							.filter(Objects::nonNull)
							.findFirst()
							.orElse(question.getRecommendedOption())
			);

			reportData.setFinalDecision("After duly considering all representation(s) submitted by candidate(s) for this question and based on the advice of subject expert(s) the final answer key may be as under:");
		}

		reportData.setNoRepresentationCase(isNoRepresentationCase);

		return reportData;
	}

	public byte[] generateExpertReviewReport(ReportRequestDTO request) throws Exception {

		ReportDataDTO reportData = getReportData(request);

		if ("AMBIGUOUS".equalsIgnoreCase(reportData.getFinalAnswerKey())) {
			throw new IllegalStateException(
					"Status of final answer key for this question is still ambigious, Please assign expert or approver."
			);
		}

		String examDateStr = reportData.getExamDate() != null
				? reportData.getExamDate().format(
				java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy (EEEE)")
		)
				: "..........";

		Map<String, Object> parameters = new HashMap<>();

		parameters.put("EXAM_NAME", reportData.getExamName());
		parameters.put("EXAM_DATE", examDateStr);
		parameters.put("PAPER", reportData.getPaper());

		parameters.put("SET_A_NO", reportData.getSetANo());
		parameters.put("SET_B_NO", reportData.getSetBNo());
		parameters.put("SET_C_NO", reportData.getSetCNo());
		parameters.put("SET_D_NO", reportData.getSetDNo());

		parameters.put("PROVISIONAL_ANSWER_KEY",
				reportData.getProvisionalAnswerKey());

		parameters.put("TOTAL_REPRESENTATIONS",
				reportData.getTotalRepresentations());

		parameters.put("SUPPORTING_DOCUMENTS",
				reportData.getSupportingDocuments());

		parameters.put("FINAL_ANSWER_KEY",
				reportData.getFinalAnswerKey());

		parameters.put("FINAL_DECISION",
				reportData.getFinalDecision());

		parameters.put("NO_REPRESENTATION_CASE",
				reportData.getNoRepresentationCase());

		InputStream jrxmlStream = getClass()
				.getResourceAsStream("/reports/expert_review_report.jrxml");

		if (jrxmlStream == null) {
			throw new RuntimeException(
					"expert_review_report.jrxml not found in resources/reports/"
			);
		}

		JasperReport jasperReport =
				JasperCompileManager.compileReport(jrxmlStream);

		JRBeanCollectionDataSource dataSource =
				new JRBeanCollectionDataSource(

						reportData.getExpertReviews().isEmpty()
								? List.of(new ExpertReviewDTO())
								: reportData.getExpertReviews()
				);

		JasperPrint jasperPrint =
				JasperFillManager.fillReport(
						jasperReport,
						parameters,
						dataSource
				);

		byte[] mainPdf =
				JasperExportManager.exportReportToPdf(jasperPrint);

		List<byte[]> allPdfs = new ArrayList<>();

		allPdfs.add(mainPdf);

		// =========================
		// ATTACHMENTS
		// =========================

		List<FileAttachmentDTO> attachments =
				getAllAttachments(reportData.getMasterQnCode());

		for (FileAttachmentDTO file : attachments) {

			byte[] fileBytes =
					downloadFileFromMinio(file.getFileStoreId());

			String lower =
					file.getFileName().toLowerCase();

			if (
					lower.endsWith(".png")
							|| lower.endsWith(".jpg")
							|| lower.endsWith(".jpeg")
			) {

				byte[] imagePdf =
						convertImageToPdf(fileBytes);

				allPdfs.add(imagePdf);

			} else if (lower.endsWith(".pdf")) {

				allPdfs.add(fileBytes);
			}
		}

		return mergeAllPdfs(allPdfs);
	}


	private List<FileAttachmentDTO> getAllAttachments(String masterQnCode) {

		List<FileAttachmentDTO> files = new ArrayList<>();

		// Expert files
		List<ExpertReview> expertReviews =
				expertReviewRepository.findByMasterQnCode(masterQnCode);

		for (ExpertReview er : expertReviews) {

			if (er.getFileName() != null && er.getFileStoreId() != null) {

				FileAttachmentDTO dto = new FileAttachmentDTO();

				dto.setFileName(er.getFileName());
				dto.setFileStoreId(er.getFileStoreId());

				files.add(dto);
			}
		}

		// Approver files
		List<Resolutions> resolutions =
				resolutionRepo.findByMasterQnCode(masterQnCode);

		for (Resolutions res : resolutions) {

			if (res.getFileName() != null && res.getFileStoreId() != null) {

				FileAttachmentDTO dto = new FileAttachmentDTO();

				dto.setFileName(res.getFileName());
				dto.setFileStoreId(res.getFileStoreId());

				files.add(dto);
			}
		}

		return files;
	}

	private byte[] downloadFileFromMinio(String fileStoreId) throws Exception {

		Iterable<Result<Item>> results = minioClient.listObjects(
				ListObjectsArgs.builder()
						.bucket(qpaperBucket)
						.recursive(true)
						.build()
		);

		String objectPath = null;

		for (Result<Item> result : results) {
			Item item = result.get();

			if (item.objectName().endsWith(fileStoreId)) {
				objectPath = item.objectName();
				break;
			}
		}

		if (objectPath == null) {
			throw new RuntimeException("File not found in MinIO: " + fileStoreId);
		}

		InputStream stream = minioClient.getObject(
				GetObjectArgs.builder()
						.bucket(qpaperBucket)
						.object(objectPath)
						.build()
		);

		return stream.readAllBytes();
	}

	private byte[] convertImageToPdf(byte[] imageBytes) throws Exception {

		BufferedImage bufferedImage =
				ImageIO.read(new ByteArrayInputStream(imageBytes));

		ByteArrayOutputStream baos = new ByteArrayOutputStream();

		Document document = new Document(
				new Rectangle(
						bufferedImage.getWidth(),
						bufferedImage.getHeight()
				)
		);

		PdfWriter.getInstance(document, baos);

		document.open();

		Image image = Image.getInstance(imageBytes);

		image.setAbsolutePosition(0, 0);

		image.scaleToFit(
				bufferedImage.getWidth(),
				bufferedImage.getHeight()
		);

		document.add(image);

		document.close();

		return baos.toByteArray();
	}

	private byte[] mergeAllPdfs(List<byte[]> pdfs) throws Exception {

		PDFMergerUtility merger = new PDFMergerUtility();

		ByteArrayOutputStream baos = new ByteArrayOutputStream();

		List<File> tempFiles = new ArrayList<>();

		for (int i = 0; i < pdfs.size(); i++) {

			File tempFile = File.createTempFile("merged_" + i, ".pdf");

			try (FileOutputStream fos = new FileOutputStream(tempFile)) {
				fos.write(pdfs.get(i));
			}

			tempFiles.add(tempFile);

			merger.addSource(tempFile);
		}

		merger.setDestinationStream(baos);

		merger.mergeDocuments(
				IOUtils.createMemoryOnlyStreamCache()
		);

		// cleanup
		for (File file : tempFiles) {
			file.delete();
		}

		return baos.toByteArray();
	}


	public List<Integer> getQuestionNumbers(String examIdentifier, String name) {

		ExamData examData = examDataRepository.findByExamIdentifier(examIdentifier)
				.orElseThrow(() -> new IllegalArgumentException(
						"No exam found for identifier: " + examIdentifier));

		Subject subject = subjectRepository.findByExamDataIdAndName(examData.getId(), name)
				.orElseThrow(() -> new IllegalArgumentException(
						"No subject found: " + name));

		return masterQuestionRepository
				.findByExamIdentifierAndSubjectId(examIdentifier, subject.getId())
				.stream()
				.map(MasterQuestion::getSetANo)
				.filter(setANo -> setANo != null)
				.distinct()
				.sorted()
				.collect(Collectors.toList());
	}

	/**
	 * Builds endorsement rows for the "Answer key endorsed by" table.
	 *
	 * Logic:
	 *  - For each ExpertReview, resolve the question's set-specific number
	 *    (setANo / setBNo / etc.) from MasterQuestion via masterQnCode.
	 *  - Group question numbers by expert name.
	 *  - Compress consecutive numbers into ranges (e.g. 1,2,3,5 → "1-3, 5").
	 *  - Invert the map: group experts who reviewed the EXACT same set of
	 *    question numbers together → one table row per unique q-number set.
	 *  - Up to 4 experts per row (matches the JRXML).
	 */
	private List<ExpertEndorsementRow> buildEndorsementRows(
			String examIdentifier,
			String series,          // "A","B","C","D"
			Long subjectId) {

		// ── 1. Fetch all expert reviews for this exam ──────────────────────
		// ── 1. Fetch all expert reviews for this exam ──────────────────────
		List<ExpertReview> reviews =
				expertReviewRepository.findByMasterQnCodeIn(
						masterQuestionRepository
								.findByExamIdentifierAndSubjectId(examIdentifier, subjectId)
								.stream()
								.map(MasterQuestion::getMasterQnCode)
								.collect(Collectors.toList()));
		if (reviews == null || reviews.isEmpty()) {
			log.warn("No expert reviews found for examIdentifier={}, subjectId={}", examIdentifier, subjectId);
			List<ExpertEndorsementRow> emptyRows = new ArrayList<>();
			emptyRows.add(new ExpertEndorsementRow("No Expert Reviews", null, null, null, null));
			return emptyRows;
		}
		log.info("First Expert reviews" , reviews.getFirst().getReviewText());
		// ── 2. Build masterQnCode → set-specific Q.No map ─────────────────
		Map<String, Integer> codeToQNo = new HashMap<>();
		List<MasterQuestion> questions = masterQuestionRepository.findByExamIdentifierAndSubjectId(examIdentifier, subjectId);

		for (MasterQuestion q : questions) {
			Integer qNo = switch (series) {
				case "A" -> q.getSetANo();
				case "B" -> q.getSetBNo();
				case "C" -> q.getSetCNo();
				case "D" -> q.getSetDNo();
				default  -> q.getSetANo();
			};
			if (qNo != null) {
				codeToQNo.put(q.getMasterQnCode(), qNo);
			}
		}

		// ── 3. Group question numbers by expert name ───────────────────────
		// expertName → sorted set of Q.Nos they reviewed
		// 4. Group Q.Nos by expert IDENTIFIER (key), track name for display
		Map<String, TreeSet<Integer>> expertToQNos = new LinkedHashMap<>();
		Map<String, String> identifierToName = new HashMap<>();          // ← ADD
		for (ExpertReview r : reviews) {
			Integer qNo = codeToQNo.get(r.getMasterQnCode());
			if (qNo == null) continue;
			expertToQNos
					.computeIfAbsent(r.getExpertIdentifier(), k -> new TreeSet<>()) // ← identifier
					.add(qNo);
			identifierToName.put(r.getExpertIdentifier(), r.getExpertName());        // ← store name
		}
		log.info("Expert to question nums,{}",expertToQNos);
		// 5. Invert: experts with same Q.No set share one row
		//Experts with identical sets of question numbers get grouped together.
		Map<String, List<String>> qNosKeyToExperts = new LinkedHashMap<>();
		for (Map.Entry<String, TreeSet<Integer>> e : expertToQNos.entrySet()) {
			String key = e.getValue().stream()
					.map(String::valueOf)
					.collect(Collectors.joining(","));
			qNosKeyToExperts
					.computeIfAbsent(key, k -> new ArrayList<>())
					.add(identifierToName.get(e.getKey()));   // ← resolve name for display
		}
		// ── 5. Build display rows ──────────────────────────────────────────
		// ── 5. Build display rows ──────────────────────────────────────────
		List<ExpertEndorsementRow> rows = new ArrayList<>();
		for (Map.Entry<String, List<String>> entry : qNosKeyToExperts.entrySet()) {
			List<Integer> qNos = Arrays.stream(entry.getKey().split(","))
					.map(Integer::parseInt)
					.collect(Collectors.toList());

			String rangeDisplay = toRangeString(qNos);
			List<String> experts = entry.getValue();

			// Split experts into chunks of 4 → each chunk becomes one row
			int chunkSize = 4;
			for (int i = 0; i < experts.size(); i += chunkSize) {
				List<String> chunk = experts.subList(i, Math.min(i + chunkSize, experts.size()));

				// First chunk shows the range, continuation rows show "contd..."
				String rangeLabel = (i == 0) ? rangeDisplay : "(contd.)";

				rows.add(new ExpertEndorsementRow(
						rangeLabel,
						chunk.size() > 0 ? chunk.get(0) : null,
						chunk.size() > 1 ? chunk.get(1) : null,
						chunk.size() > 2 ? chunk.get(2) : null,
						chunk.size() > 3 ? chunk.get(3) : null
				));
			}
		}

		return rows;
	}

	/**
	 * Converts a sorted list of integers into a compact range string.
	 * e.g. [1,2,3,5,6,10] → "1-3, 5-6, 10"
	 */
	private String toRangeString(List<Integer> sorted) {
		if (sorted == null || sorted.isEmpty()) return "";
		StringBuilder sb = new StringBuilder();
		int start = sorted.get(0), end = start;
		for (int i = 1; i < sorted.size(); i++) {
			if (sorted.get(i) == end + 1) {
				end = sorted.get(i);
			} else {
				sb.append(start == end ? start : start + "-" + end).append("; ");
				start = end = sorted.get(i);
			}
		}
		sb.append(start == end ? start : start + "-" + end);
		return sb.toString();
	}


	public ByteArrayInputStream exportContestsToExcel(String examIdentifier, String subject) throws IOException {
		// 1. Added Sl. No. to the columns array
		String[] columns = {"Sl. No.", "Representation No.", "Candidate Name", "Email", "Exam Name", "Subject", "Created At", "Rep Count", "Files Count"};

		try (Workbook workbook = new XSSFWorkbook();
			 ByteArrayOutputStream out = new ByteArrayOutputStream()) {

			Sheet sheet = workbook.createSheet("Filtered Report");

			// Header Logic
			Row headerRow = sheet.createRow(0);
			CellStyle headerStyle = workbook.createCellStyle();
			Font font = workbook.createFont();
			font.setBold(true);
			headerStyle.setFont(font);

			for (int i = 0; i < columns.length; i++) {
				Cell cell = headerRow.createCell(i);
				cell.setCellValue(columns[i]);
				cell.setCellStyle(headerStyle);
			}

			// Fetch Data
			List<FinalSubmission> contests = finalSubmissionRepo.findByExamIdentifierAndSubject(examIdentifier, subject);

			int rowIdx = 1;
			int serialNo = 1; // 2. Initialize serial number counter

			for (FinalSubmission contest : contests) {
				Row row = sheet.createRow(rowIdx++);

				// 3. Populate Sl. No. and shift other indexes by 1
				row.createCell(0).setCellValue(serialNo++);
				row.createCell(1).setCellValue(contest.getAcknowledgementNo());
				row.createCell(2).setCellValue(contest.getCandidateName());
				row.createCell(3).setCellValue(contest.getCandidateEmail());
				row.createCell(4).setCellValue(contest.getExamIdentifier());
				row.createCell(5).setCellValue(contest.getSubject());
				row.createCell(6).setCellValue(contest.getCreatedAt() != null ? contest.getCreatedAt().toString() : "");
				row.createCell(7).setCellValue(contest.getTotalContestsSubmitted());
				row.createCell(8).setCellValue(contest.getTotalContestsSubmitted() * 3);
			}

			// Auto-size columns for better readability
			for (int i = 0; i < columns.length; i++) {
				sheet.autoSizeColumn(i);
			}

			workbook.write(out);
			return new ByteArrayInputStream(out.toByteArray());
		}
	}

	public ByteArrayInputStream exportCandidateRepresentationsToExcel(String examIdentifier, String subject, Integer questionNumber) throws IOException {
		ExamData examData = examDataRepository.findByExamIdentifier(examIdentifier)
				.orElseThrow(() -> new IllegalArgumentException("No exam found for identifier: " + examIdentifier));

		Subject subjectTable = subjectRepository.findByExamDataIdAndName(examData.getId(), subject)
				.orElseThrow(() -> new IllegalArgumentException("No subject found: " + subject));

		String masterQnCode = repository.findMasterQnCodeFromSetA(
				examIdentifier,
				subjectTable.getId(),
				questionNumber
		);

		if (masterQnCode == null) {
			throw new IllegalArgumentException("Invalid question number (Set A): " + questionNumber);
		}

		MasterQuestion mq = masterQuestionRepository.findByMasterQnCode(masterQnCode)
				.orElseThrow(() -> new IllegalArgumentException("No master question found for masterQnCode: " + masterQnCode));

		List<ExamObjection> objections = repository.findByMasterQnCodeAndStatusSubmittedOrResolved(masterQnCode);

		String[] columns = {"Sl. No.", "Set Question", "Roll No.", "Candidate Name", "Answer Key as per Candidate", "Representations Description", "Reference"};

		try (Workbook workbook = new XSSFWorkbook();
			 ByteArrayOutputStream out = new ByteArrayOutputStream()) {

			Sheet sheet = workbook.createSheet("Representations Report");

			// Set mapping string format e.g., 10(A), 23(B), 76(C), 88(D)
			String setMapping = String.format("%s(A), %s(B), %s(C), %s(D)",
					mq.getSetANo() != null ? mq.getSetANo().toString() : "-",
					mq.getSetBNo() != null ? mq.getSetBNo().toString() : "-",
					mq.getSetCNo() != null ? mq.getSetCNo().toString() : "-",
					mq.getSetDNo() != null ? mq.getSetDNo().toString() : "-");

			// Header Info Row
			Row infoRow = sheet.createRow(0);
			CellStyle infoStyle = workbook.createCellStyle();
			Font infoFont = workbook.createFont();
			infoFont.setBold(true);
			infoStyle.setFont(infoFont);

			Cell cellExam = infoRow.createCell(0);
			cellExam.setCellValue("Exam: " + examIdentifier);
			cellExam.setCellStyle(infoStyle);

			Cell cellSubject = infoRow.createCell(2);
			cellSubject.setCellValue("Subject: " + subject);
			cellSubject.setCellStyle(infoStyle);

			Cell cellMapping = infoRow.createCell(4);
			cellMapping.setCellValue("Set Mapping: " + setMapping);
			cellMapping.setCellStyle(infoStyle);

			// Blank Row at index 1

			// Table Headers Row at index 2
			Row headerRow = sheet.createRow(2);
			CellStyle headerStyle = workbook.createCellStyle();
			Font font = workbook.createFont();
			font.setBold(true);
			headerStyle.setFont(font);

			for (int i = 0; i < columns.length; i++) {
				Cell cell = headerRow.createCell(i);
				cell.setCellValue(columns[i]);
				cell.setCellStyle(headerStyle);
			}

			// Data rows starting from index 3
			int rowIdx = 3;
			int serialNo = 1;

			// Cell style with wrap text enabled for Reference column
			CellStyle wrapStyle = workbook.createCellStyle();
			wrapStyle.setWrapText(true);

			for (ExamObjection c : objections) {
				Row row = sheet.createRow(rowIdx++);

				row.createCell(0).setCellValue(serialNo++);
				
				String setQuestion = String.format("%s-%s", 
						c.getSet() != null ? c.getSet() : "-",
						c.getQnNum() != null ? c.getQnNum().toString() : "-");
				row.createCell(1).setCellValue(setQuestion);
				
				row.createCell(2).setCellValue(c.getCandidateRollNum() != null ? c.getCandidateRollNum() : "");
				row.createCell(3).setCellValue(c.getCandidateName() != null ? c.getCandidateName() : "");
				row.createCell(4).setCellValue(c.getCandidateOption() != null ? c.getCandidateOption() : "");
				row.createCell(5).setCellValue(c.getReason() != null ? c.getReason() : "");

				// Format Reference
				List<String> uniqueSources = new ArrayList<>();
				if (c.getContestFiles() != null) {
					uniqueSources = c.getContestFiles().stream()
							.map(ContestFile::getSource)
							.filter(Objects::nonNull)
							.filter(s -> !s.trim().isEmpty())
							.distinct()
							.collect(Collectors.toList());
				}

				StringBuilder refBuilder = new StringBuilder();
				for (int i = 0; i < uniqueSources.size(); i++) {
					if (i > 0) {
						refBuilder.append("\n");
					}
					refBuilder.append(i + 1).append(". ").append(uniqueSources.get(i));
				}

				Cell refCell = row.createCell(6);
				refCell.setCellValue(refBuilder.toString());
				refCell.setCellStyle(wrapStyle);
			}

			// Auto-size columns for better readability
			for (int i = 0; i < columns.length; i++) {
				sheet.autoSizeColumn(i);
			}

			workbook.write(out);
			return new ByteArrayInputStream(out.toByteArray());
		}
	}

}


