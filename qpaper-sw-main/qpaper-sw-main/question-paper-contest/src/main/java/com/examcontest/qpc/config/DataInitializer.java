//////package com.examcontest.qpc.config;
//////
//////import com.examcontest.qpc.entity.*;
//////import com.examcontest.qpc.repository.*;
//////import lombok.RequiredArgsConstructor;
//////import lombok.extern.slf4j.Slf4j;
//////import org.springframework.boot.CommandLineRunner;
//////import org.springframework.stereotype.Component;
//////import org.springframework.transaction.annotation.Transactional;
//////
//////import java.util.ArrayList;
//////import java.util.Arrays;
//////import java.util.Collections;
//////import java.util.List;
//////import java.util.Random;
//////
//////@Component
//////@RequiredArgsConstructor
//////@Slf4j
//////public class DataInitializer implements CommandLineRunner {
//////
//////    private final SubjectRepository subjectRepository;
//////    private final ExpertRepository expertRepository;
//////    private final MasterQuestionRepository masterQuestionRepository;
//////    private final QuestionExpertMappingRepository questionExpertMappingRepository;
//////
//////    @Override
//////    @Transactional
//////    public void run(String... args) {
//////        if (subjectRepository.count() > 0) {
//////            log.info("Database already initialized. Skipping data initialization.");
//////            return;
//////        }
//////
//////        log.info("Initializing database with sample data...");
//////
//////        // Create Subjects
//////        Subject economy = createSubject("Economy");
//////        Subject polity = createSubject("Polity");
//////        Subject history = createSubject("History");
//////        Subject geography = createSubject("Geography");
//////        Subject science = createSubject("Science");
//////        List<Subject> allSubjects = Arrays.asList(economy, polity, history, geography, science);
//////
//////        log.info("Created {} subjects", subjectRepository.count());
//////
//////        // Create Experts
//////        Expert rajeshKumar = createExpert("Rajesh Kumar", "rajesh.kumar@expert.in");
//////        Expert priyankaReddy = createExpert("Priyanka Reddy", "priyanka.reddy@expert.in");
//////        Expert arunSharma = createExpert("Arun Sharma", "arun.sharma@expert.in");
//////        Expert kavitaPatel = createExpert("Kavita Patel", "kavita.patel@expert.in");
//////        Expert vijayNair = createExpert("Vijay Nair", "vijay.nair@expert.in");
//////        Expert deepikaSingh = createExpert("Deepika Singh", "deepika.singh@expert.in");
//////        List<Expert> allExperts = Arrays.asList(rajeshKumar, priyankaReddy, arunSharma, kavitaPatel, vijayNair, deepikaSingh);
//////
//////        log.info("Created {} experts", expertRepository.count());
//////
//////        // Create 80 Master Questions for UPSC 2024
//////        List<MasterQuestion> allMasterQuestions = new ArrayList<>();
//////        Random random = new Random();
//////        String[] possibleAnswers = {"A", "B", "C", "D"};
//////
//////        for (int i = 1; i <= 80; i++) {
//////            String masterQnCode = String.format("UPSC_2024_%03d", i); // e.g., UPSC_2024_001, UPSC_2024_002...
//////            String questionText = "Question text for " + masterQnCode + ". This is a sample question."; // Generic text
//////
//////            // Cycle through subjects
//////            Subject currentSubject = allSubjects.get((i - 1) % allSubjects.size());
//////
//////            MasterQuestion q = createQuestion(
//////                    masterQnCode,
//////                    "UPSC",
//////                    2024,            // Fixed examYear
//////                    i,
//////                    80-i+1, // setBNo (1-5)
//////                    i, // setCNo (1-5)
//////                    80-i+1, // setDNo (1-5)
//////                    possibleAnswers[random.nextInt(possibleAnswers.length)], // Random key answer
//////                    questionText,
//////                    currentSubject
//////            );
//////            allMasterQuestions.add(q);
//////        }
//////
//////        log.info("Created {} questions", masterQuestionRepository.count());
//////
//////        // Map Experts to Questions
//////        // Each question will be mapped to 2-3 random experts
//////        for (MasterQuestion question : allMasterQuestions) {
//////            // Shuffle the expert list to get a random order
//////            Collections.shuffle(allExperts);
//////            // Select 2 or 3 experts for this question
//////            int numExpertsToAssign = random.nextInt(2) + 2; // will be 2 or 3
//////            List<Expert> expertsForQuestion = allExperts.subList(0, numExpertsToAssign);
//////            mapExpertToQuestion(question, expertsForQuestion);
//////        }
//////
//////        log.info("Created {} question-expert mappings", questionExpertMappingRepository.count());
//////
//////
//////        log.info("Database initialization completed successfully!");
//////        log.info("Total Subjects: {}", subjectRepository.count());
//////        log.info("Total Experts: {}", expertRepository.count());
//////        log.info("Total Questions: {}", masterQuestionRepository.count());
//////        log.info("Total Question-Expert Mappings: {}", questionExpertMappingRepository.count());
//////    }
//////
//////    private Subject createSubject(String name) {
//////        Subject subject = new Subject();
//////        subject.setName(name);
//////        return subjectRepository.save(subject);
//////    }
//////
//////    private Expert createExpert(String name, String email) {
//////        Expert expert = new Expert();
//////        expert.setName(name);
//////        expert.setEmail(email);
//////        return expertRepository.save(expert);
//////    }
//////
//////    private MasterQuestion createQuestion(String code, String examName, Integer examYear,
//////                                          Integer setANo, Integer setBNo, Integer setCNo, Integer setDNo,
//////                                          String keyAnswer, String questionText, Subject subject) {
//////        MasterQuestion question = new MasterQuestion();
//////        question.setMasterQnCode(code);
//////        question.setExamName(examName);
//////        question.setExamYear(examYear);
//////        question.setSetANo(setANo);
//////        question.setSetBNo(setBNo);
//////        question.setSetCNo(setCNo);
//////        question.setSetDNo(setDNo);
//////        question.setKeyAnswer(keyAnswer);
//////        question.setQuestionText(questionText); // Added questionText
//////        question.setSubject(subject);
//////        return masterQuestionRepository.save(question);
//////    }
//////
//////    private void mapExpertToQuestion(MasterQuestion question, List<Expert> experts) {
//////        for (Expert expert : experts) {
//////            QuestionExpertMapping mapping = new QuestionExpertMapping();
//////            mapping.setMasterQnCode(question.getMasterQnCode());
//////            mapping.setExpertIdentifier(String.valueOf(expert.getId()));
//////            questionExpertMappingRepository.save(mapping);
//////        }
//////    }
//////}
////
////
////package com.examcontest.qpc.config;
////
////import com.examcontest.qpc.entity.*;
////import com.examcontest.qpc.repository.*;
////import lombok.RequiredArgsConstructor;
////import lombok.extern.slf4j.Slf4j;
////import org.springframework.boot.CommandLineRunner;
////import org.springframework.stereotype.Component;
////import org.springframework.transaction.annotation.Transactional;
////
////import java.util.ArrayList;
////import java.util.Arrays;
////import java.util.List;
////import java.util.Random;
////
////@Component
////@RequiredArgsConstructor
////@Slf4j
////public class DataInitializer implements CommandLineRunner {
////
////    private final SubjectRepository subjectRepository;
////    private final MasterQuestionRepository masterQuestionRepository;
////    private final QuestionExpertMappingRepository questionExpertMappingRepository;
////
////    @Override
////    @Transactional
////    public void run(String... args) {
////        if (subjectRepository.count() > 0) {
////            log.info("Database already initialized. Skipping data initialization.");
////            return;
////        }
////
////        log.info("Initializing database with sample data...");
////
////        // Create Subjects
//////        Subject generalStudies = createSubject("Subject1", "UPSC", "2024");
//////        Subject csat = createSubject("Subject2", "UPSC", "2024");
////
//////        List<Subject> allSubjects = Arrays.asList(generalStudies, csat);
////
////        log.info("Created {} subjects", subjectRepository.count());
////
////        // Expert Details (UUID and Name)
////        String expertUuid = "550e8400-e29b-41d4-a716-446655440000";
////        String expertName = "Dr. Rajesh Kumar";
////
////        log.info("Using Expert: {} ({})", expertName, expertUuid);
////
////        // Create Master Questions
////        List<MasterQuestion> allMasterQuestions = new ArrayList<>();
////        Random random = new Random();
////        String[] possibleAnswers = {"A", "B", "C", "D"};
////
////        // Create 40 questions for subject 1 (UPSC 2024)
////        for (int i = 1; i <= 40; i++) {
////            String masterQnCode = String.format("UPSC_2024_subject1_%03d", i);
////            String questionText = "Subject 1 Question " + i + ": This is a sample question about Indian governance, economy, or current affairs.";
////
////            MasterQuestion q = createQuestion(
////                    masterQnCode,
////                    "UPSC",
////                    2024,
////                    i,                    // setANo
////                    i + 40,              // setBNo (41-80)
////                    random.nextInt(100) + 1,  // setCNo (random)
////                    random.nextInt(100) + 1,  // setDNo (random)
////                    possibleAnswers[random.nextInt(possibleAnswers.length)],
////                    questionText,
////                    generalStudies
////            );
////            allMasterQuestions.add(q);
////        }
////
////        // Create 40 questions for subject 2 (UPSC 2024)
////        for (int i = 1; i <= 40; i++) {
////            String masterQnCode = String.format("UPSC_2024_subject2_%03d", i);
////            String questionText = "Subject 2 Question " + i + ": This is a sample question about comprehension, logical reasoning, or analytical ability.";
////
////            MasterQuestion q = createQuestion(
////                    masterQnCode,
////                    "UPSC",
////                    2024,
////                    i,                    // setANo
////                    i + 40,              // setBNo (41-80)
////                    random.nextInt(100) + 1,  // setCNo (random)
////                    random.nextInt(100) + 1,  // setDNo (random)
////                    possibleAnswers[random.nextInt(possibleAnswers.length)],
////                    questionText,
////                    csat
////            );
////            allMasterQuestions.add(q);
////        }
////
////        log.info("Created {} questions", masterQuestionRepository.count());
////
////        // Map Expert to ALL Questions (same expert for all)
////        for (MasterQuestion question : allMasterQuestions) {
////            mapExpertToQuestion(question, expertUuid, expertName);
////        }
////
////        log.info("Created {} question-expert mappings", questionExpertMappingRepository.count());
////
////        log.info("Database initialization completed successfully!");
////        log.info("Total Subjects: {}", subjectRepository.count());
////        log.info("Total Questions: {}", masterQuestionRepository.count());
////        log.info("Total Question-Expert Mappings: {}", questionExpertMappingRepository.count());
////    }
////
//////    private Subject createSubject(String name, String examName, String examYear) {
//////        Subject subject = new Subject();
//////        subject.setName(name);
//////        subject.setExamName(examName);
//////        subject.setExamyear(examYear);
//////        subject.setExamidentifier("UPSC_2024");
//////        return subjectRepository.save(subject);
//////    }
////
////    private MasterQuestion createQuestion(String code, String examName, Integer examYear,
////                                          Integer setANo, Integer setBNo, Integer setCNo, Integer setDNo,
////                                          String keyAnswer, String questionText, Subject subject) {
////        MasterQuestion question = new MasterQuestion();
////        question.setMasterQnCode(code);
////        question.setExamName(examName);
////        question.setExamYear(examYear);
////        question.setSetANo(setANo);
////        question.setSetBNo(setBNo);
////        question.setSetCNo(setCNo);
////        question.setSetDNo(setDNo);
////        question.setKeyAnswer(keyAnswer);
////        question.setQuestionText(questionText);
////        question.setSubject(subject);
////        return masterQuestionRepository.save(question);
////    }
////
////    private void mapExpertToQuestion(MasterQuestion question, String expertUuid, String expertName) {
////        QuestionExpertMapping mapping = new QuestionExpertMapping();
////        mapping.setMasterQnCode(question.getMasterQnCode());
////        mapping.setExpertIdentifier(expertUuid);
////        mapping.setExpertName(expertName);
////        questionExpertMappingRepository.save(mapping);
////    }
////}
//
//
//package com.examcontest.qpc.config;
//
//import com.examcontest.qpc.entity.*;
//import com.examcontest.qpc.repository.*;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.boot.CommandLineRunner;
//import org.springframework.stereotype.Component;
//import org.springframework.transaction.annotation.Transactional;
//
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.List;
//import java.util.Random;
//
//@Component
//@RequiredArgsConstructor
//@Slf4j
//public class DataInitializer implements CommandLineRunner {
//
//    private final SubjectRepository subjectRepository;
//    private final MasterQuestionRepository masterQuestionRepository;
//    private final QuestionExpertMappingRepository questionExpertMappingRepository;
//
//    @Override
//    @Transactional
//    public void run(String... args) {
//        if (subjectRepository.count() > 0) {
//            log.info("Database already initialized. Skipping data initialization.");
//            return;
//        }
//
//        log.info("Initializing database with sample data...");
//
//        // Create Subjects
//        Subject generalStudies = createSubject("Subject1", "UPSC", "2024");
//        Subject csat = createSubject("Subject2", "UPSC", "2024");
//
//        List<Subject> allSubjects = Arrays.asList(generalStudies, csat);
//
//        log.info("Created {} subjects", subjectRepository.count());
//
//        // Expert Details (UUID and Name)
//        String expertUuid = "550e8400-e29b-41d4-a716-446655440000";
//        String expertName = "Dr. Rajesh Kumar";
//
//        log.info("Using Expert: {} ({})", expertName, expertUuid);
//
//        // Create Master Questions
//        List<MasterQuestion> allMasterQuestions = new ArrayList<>();
//        Random random = new Random();
//        String[] possibleAnswers = {"A", "B", "C", "D"};
//
//        // Create 40 questions for subject 1 (UPSC 2024)
//        for (int i = 1; i <= 40; i++) {
//            String masterQnCode = String.format("UPSC_2024_subject1_%03d", i);
//            String questionText = "Subject 1 Question " + i + ": This is a sample question about Indian governance, economy, or current affairs.";
//
//            MasterQuestion q = createQuestion(
//                    masterQnCode,
//                    "UPSC",
//                    2024,
//                    i,                    // setANo
//                    i + 40,              // setBNo (41-80)
//                    random.nextInt(100) + 1,  // setCNo (random)
//                    random.nextInt(100) + 1,  // setDNo (random)
//                    possibleAnswers[random.nextInt(possibleAnswers.length)],
//                    questionText,
//                    generalStudies
//            );
//            allMasterQuestions.add(q);
//        }
//
//        // Create 40 questions for subject 2 (UPSC 2024)
//        for (int i = 1; i <= 40; i++) {
//            String masterQnCode = String.format("UPSC_2024_subject2_%03d", i);
//            String questionText = "Subject 2 Question " + i + ": This is a sample question about comprehension, logical reasoning, or analytical ability.";
//
//            MasterQuestion q = createQuestion(
//                    masterQnCode,
//                    "UPSC",
//                    2024,
//                    i,                    // setANo
//                    i + 40,              // setBNo (41-80)
//                    random.nextInt(100) + 1,  // setCNo (random)
//                    random.nextInt(100) + 1,  // setDNo (random)
//                    possibleAnswers[random.nextInt(possibleAnswers.length)],
//                    questionText,
//                    csat
//            );
//            allMasterQuestions.add(q);
//        }
//
//        log.info("Created {} questions", masterQuestionRepository.count());
//
//        // Map Expert to ALL Questions (same expert for all)
//        for (MasterQuestion question : allMasterQuestions) {
//            mapExpertToQuestion(question, expertUuid, expertName);
//        }
//
//        log.info("Created {} question-expert mappings", questionExpertMappingRepository.count());
//
//        log.info("Database initialization completed successfully!");
//        log.info("Total Subjects: {}", subjectRepository.count());
//        log.info("Total Questions: {}", masterQuestionRepository.count());
//        log.info("Total Question-Expert Mappings: {}", questionExpertMappingRepository.count());
//    }
//
//    private Subject createSubject(String name, String examName, String examYear) {
//        Subject subject = new Subject();
//        subject.setName(name);
//        subject.setExamName(examName);
//        subject.setExamyear(examYear);
//        subject.setExamidentifier("UPSC_2024");
//        return subjectRepository.save(subject);
//    }
//
//    private MasterQuestion createQuestion(String code, String examName, Integer examYear,
//                                          Integer setANo, Integer setBNo, Integer setCNo, Integer setDNo,
//                                          String keyAnswer, String questionText, Subject subject) {
//        MasterQuestion question = new MasterQuestion();
//        question.setMasterQnCode(code);
//        question.setExamName(examName);
//        question.setExamYear(examYear);
//        question.setSetANo(setANo);
//        question.setSetBNo(setBNo);
//        question.setSetCNo(setCNo);
//        question.setSetDNo(setDNo);
//        question.setKeyAnswer(keyAnswer);
//        question.setQuestionText(questionText);
//        question.setSubject(subject);
//        return masterQuestionRepository.save(question);
//    }
//
//    private void mapExpertToQuestion(MasterQuestion question, String expertUuid, String expertName) {
//        QuestionExpertMapping mapping = new QuestionExpertMapping();
//        mapping.setMasterQnCode(question.getMasterQnCode());
//        mapping.setExpertIdentifier(expertUuid);
//        mapping.setExpertName(expertName);
//        questionExpertMappingRepository.save(mapping);
//    }
//}
