package ch.zhaw.freelancer4u.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import ch.zhaw.freelancer4u.model.Company;
import ch.zhaw.freelancer4u.model.Job;
import ch.zhaw.freelancer4u.model.JobState;
import ch.zhaw.freelancer4u.model.JobType;
import ch.zhaw.freelancer4u.repository.CompanyRepository;
import ch.zhaw.freelancer4u.repository.JobRepository;
import ch.zhaw.freelancer4u.security.TestSecurityConfig;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestSecurityConfig.class)
public class JobServiceControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private JobRepository jobRepository;

    private String companyId;

    @BeforeEach
    void setup() {
        Company company = companyRepository.save(new Company("Service Test Company", "service@test.ch"));
        companyId = company.getId();
    }

    @Test
    void testAssignJobAsAdmin() throws Exception {
        Job job = createJob(JobState.NEW, null);
        String jsonBody = "{\"jobId\":\"" + job.getId() + "\",\"freelancerId\":\"admin.freelancer@test.ch\"}";

        mvc.perform(put("/api/service/assignjob")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody)
                .header(HttpHeaders.AUTHORIZATION, TestSecurityConfig.ADMIN))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobState").value("ASSIGNED"))
                .andExpect(jsonPath("$.freelancerId").value("admin.freelancer@test.ch"));
    }

    @Test
    void testAssignJobAsUserIsForbidden() throws Exception {
        Job job = createJob(JobState.NEW, null);
        String jsonBody = "{\"jobId\":\"" + job.getId() + "\",\"freelancerId\":\"user.freelancer@test.ch\"}";

        mvc.perform(put("/api/service/assignjob")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody)
                .header(HttpHeaders.AUTHORIZATION, TestSecurityConfig.USER))
                .andDo(print())
                .andExpect(status().isForbidden());
    }

    @Test
    void testAssignJobToMe() throws Exception {
        Job job = createJob(JobState.NEW, null);

        mvc.perform(put("/api/service/me/assignjob")
                .param("jobId", job.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, TestSecurityConfig.USER))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobState").value("ASSIGNED"))
                .andExpect(jsonPath("$.freelancerId").value(TestSecurityConfig.TEST_USER_EMAIL));
    }

    @Test
    void testCompleteJobAsAdmin() throws Exception {
        Job job = createJob(JobState.ASSIGNED, "admin.freelancer@test.ch");
        String jsonBody = "{\"jobId\":\"" + job.getId() + "\",\"freelancerId\":\"admin.freelancer@test.ch\"}";

        mvc.perform(put("/api/service/completejob")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody)
                .header(HttpHeaders.AUTHORIZATION, TestSecurityConfig.ADMIN))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobState").value("DONE"));
    }

    @Test
    void testCompleteJobWithWrongFreelancerReturnsBadRequest() throws Exception {
        Job job = createJob(JobState.ASSIGNED, "correct.freelancer@test.ch");
        String jsonBody = "{\"jobId\":\"" + job.getId() + "\",\"freelancerId\":\"wrong.freelancer@test.ch\"}";

        mvc.perform(put("/api/service/completejob")
                .contentType(MediaType.APPLICATION_JSON)
                .content(jsonBody)
                .header(HttpHeaders.AUTHORIZATION, TestSecurityConfig.ADMIN))
                .andDo(print())
                .andExpect(status().isBadRequest());
    }

    @Test
    void testCompleteMyJob() throws Exception {
        Job job = createJob(JobState.ASSIGNED, TestSecurityConfig.TEST_USER_EMAIL);

        mvc.perform(put("/api/service/me/completejob")
                .param("jobId", job.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, TestSecurityConfig.USER))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobState").value("DONE"));
    }

    @Test
    void testJobDashboard() throws Exception {
        createJob(JobState.NEW, null);
        createJob(JobState.ASSIGNED, "dashboard.freelancer@test.ch");

        mvc.perform(get("/api/service/jobdashboard")
                .param("company", companyId)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, TestSecurityConfig.ADMIN))
                .andDo(print())
                .andExpect(status().isOk());
    }

    private Job createJob(JobState state, String freelancerId) {
        Job job = new Job("Service Test Job", "Service Test Description", JobType.TEST, 42.0, companyId);
        job.setJobState(state);
        job.setFreelancerId(freelancerId);
        return jobRepository.save(job);
    }
}
