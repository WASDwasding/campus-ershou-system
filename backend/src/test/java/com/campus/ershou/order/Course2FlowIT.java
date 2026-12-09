package com.campus.ershou.order;

import com.campus.ershou.admin.AdminAccount;
import com.campus.ershou.admin.AdminMapper;
import com.campus.ershou.common.util.StudentNoHasher;
import com.campus.ershou.user.UserEntity;
import com.campus.ershou.user.UserMapper;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class Course2FlowIT {

    private static final String SELLER_NO = "91004101";
    private static final String BUYER_NO = "91004102";
    private static final String OTHER_NO = "91004103";
    private static final String ADMIN_NAME = "course2_admin_it";
    private static final Path FILE_DIR = Path.of(System.getProperty("java.io.tmpdir"), "campus-ershou-course2-it");

    @DynamicPropertySource
    static void fileDir(DynamicPropertyRegistry registry) {
        registry.add("app.file.dir", FILE_DIR::toString);
    }

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private AdminMapper adminMapper;
    @Autowired
    private StudentNoHasher hasher;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() throws Exception {
        cleanup();
        Files.createDirectories(FILE_DIR);
        insertUser(SELLER_NO, "course2_seller", "course2-seller@example.com");
        insertUser(BUYER_NO, "course2_buyer", "course2-buyer@example.com");
        insertUser(OTHER_NO, "course2_other", "course2-other@example.com");
        AdminAccount admin = new AdminAccount();
        admin.setUsername(ADMIN_NAME);
        admin.setEmail("course2-admin@example.com");
        admin.setPasswordHash(passwordEncoder.encode("AdminTest-1234"));
        admin.setStatus("ACTIVE");
        admin.setMustChangePassword(false);
        admin.setTokenVersion(1);
        adminMapper.insert(admin);
    }

    @AfterEach
    void tearDown() {
        cleanup();
    }

    @Test
    void prohibitedWhitelistInvoiceAndShipment() throws Exception {
        String seller = login(SELLER_NO);
        String buyer = login(BUYER_NO);
        String other = login(OTHER_NO);
        String admin = adminLogin();
        String fileId = upload(seller);

        mockMvc.perform(post("/api/goods")
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"盗版高数","description":"几乎全新","categoryId":2,"condition":"LIKE_NEW","price":1500,
                                 "imageFileIds":["%s"],"meetupBuildingId":1}
                                """.formatted(fileId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROHIBITED_CONTENT"))
                .andExpect(jsonPath("$.data.fieldErrors[0].field").value("title"));

        MvcResult published = mockMvc.perform(post("/api/goods")
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"高等数学","description":"几乎全新","categoryId":2,"condition":"LIKE_NEW","price":1500,
                                 "imageFileIds":["%s"],"meetupBuildingId":1}
                                """.formatted(fileId)))
                .andExpect(status().isOk())
                .andReturn();
        int goodsId = JsonPath.read(published.getResponse().getContentAsString(), "$.data.id");

        mockMvc.perform(post("/api/admin/whitelist")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"entries":[
                                  {"studentNo":"%s","name":"卖家","college":"计算机学院","status":"ACTIVE"},
                                  {"studentNo":"%s","name":"买家","college":"计算机学院","status":"LEFT"}
                                ]}
                                """.formatted(SELLER_NO, BUYER_NO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.received").value(2))
                .andExpect(jsonPath("$.data.inserted").value(2));

        mockMvc.perform(get("/api/admin/whitelist?keyword=" + BUYER_NO)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].status").value("LEFT"))
                .andExpect(jsonPath("$.data.list[0].studentNoMasked").value(hasher.mask(BUYER_NO)))
                .andExpect(jsonPath("$.data.list[0].studentNo").doesNotExist());

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":" + goodsId + ",\"quantity\":1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("LEFT_CAMPUS"));

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + other)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":" + goodsId + ",\"quantity\":1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("NOT_ON_WHITELIST"));

        mockMvc.perform(post("/api/admin/whitelist")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"entries":[{"studentNo":"%s","status":"ACTIVE"}]}
                                """.formatted(BUYER_NO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updated").value(1));

        MvcResult created = mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"goodsId\":" + goodsId + ",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andReturn();
        int orderId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");

        mockMvc.perform(get("/api/orders/" + orderId + "/invoice")
                        .header("Authorization", "Bearer " + buyer))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/orders/" + orderId + "/shipment")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_STATUS_INVALID"));

        MvcResult payment = mockMvc.perform(post("/api/orders/" + orderId + "/payments")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"channel\":\"MOCK\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String paymentNo = JsonPath.read(payment.getResponse().getContentAsString(), "$.data.paymentNo");
        mockMvc.perform(post("/api/pay/mock/" + paymentNo + "/confirm")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/orders/" + orderId + "/invoice")
                        .header("Authorization", "Bearer " + seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.simulated").value(true))
                .andExpect(jsonPath("$.data.status").value("ISSUED"))
                .andExpect(jsonPath("$.data.taxNo").value("91110000MOCK00000X"))
                .andExpect(jsonPath("$.data.disclaimer").value("这不是真实发票，不能用于报销或纳税"))
                .andExpect(jsonPath("$.data.amount").value(1500));

        mockMvc.perform(post("/api/orders/" + orderId + "/shipment")
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PICKED_UP"))
                .andExpect(jsonPath("$.data.simulated").value(true))
                .andExpect(jsonPath("$.data.trackingNo").value(org.hamcrest.Matchers.startsWith("S")));
        mockMvc.perform(post("/api/orders/" + orderId + "/shipment/advance")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_TRANSIT"));
        mockMvc.perform(post("/api/orders/" + orderId + "/shipment/advance")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DELIVERED"));
        mockMvc.perform(post("/api/orders/" + orderId + "/shipment/advance")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/orders/" + orderId)
                        .header("Authorization", "Bearer " + buyer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.invoice.status").value("ISSUED"))
                .andExpect(jsonPath("$.data.shipment.status").value("DELIVERED"));
    }

    private String login(String studentNo) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentNo\":\"" + studentNo + "\",\"password\":\"FlowTest-1\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private String adminLogin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"AdminTest-1234"}
                                """.formatted(ADMIN_NAME)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private String upload(String token) throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/files")
                        .file(jpeg())
                        .param("purpose", "GOODS")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.fileId");
    }

    private static MockMultipartFile jpeg() throws Exception {
        BufferedImage image = new BufferedImage(16, 12, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, Color.BLUE.getRGB());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", out);
        return new MockMultipartFile("file", "photo.jpg", "image/jpeg", out.toByteArray());
    }

    private void insertUser(String studentNo, String username, String email) {
        UserEntity user = new UserEntity();
        user.setStudentNoHash(hasher.hash(studentNo));
        user.setStudentNoMasked(hasher.mask(studentNo));
        user.setUsername(username);
        user.setNickname(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("FlowTest-1"));
        user.setStatus("ACTIVE");
        user.setVerifyStatus("VERIFIED");
        user.setTokenVersion(1);
        userMapper.insert(user);
    }

    private void cleanup() {
        jdbc.update("""
                DELETE s FROM order_shipments s
                INNER JOIN orders o ON o.id = s.order_id
                INNER JOIN users u ON u.id = o.buyer_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("""
                DELETE i FROM mock_invoices i
                INNER JOIN orders o ON o.id = i.order_id
                INNER JOIN users u ON u.id = o.buyer_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("""
                DELETE e FROM order_events e
                INNER JOIN orders o ON o.id = e.order_id
                INNER JOIN users u ON u.id = o.buyer_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("""
                DELETE pn FROM payment_notifies pn
                INNER JOIN payments p ON p.id = pn.payment_id
                INNER JOIN users u ON u.id = p.buyer_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("""
                DELETE p FROM payments p
                INNER JOIN users u ON u.id = p.buyer_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("""
                DELETE o FROM orders o
                INNER JOIN users u ON u.id = o.buyer_id OR u.id = o.seller_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("""
                DELETE gi FROM goods_images gi
                INNER JOIN goods g ON g.id = gi.goods_id
                INNER JOIN users u ON u.id = g.seller_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("""
                DELETE g FROM goods g
                INNER JOIN users u ON u.id = g.seller_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("""
                DELETE sf FROM stored_files sf
                INNER JOIN users u ON u.id = sf.owner_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("""
                DELETE n FROM notifications n
                INNER JOIN users u ON u.id = n.user_id
                WHERE u.email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')
                """);
        jdbc.update("DELETE FROM campus_whitelist WHERE student_no_hash IN (?, ?, ?)",
                hasher.hash(SELLER_NO), hasher.hash(BUYER_NO), hasher.hash(OTHER_NO));
        jdbc.update("DELETE FROM users WHERE email IN ('course2-seller@example.com', 'course2-buyer@example.com', 'course2-other@example.com')");
        jdbc.update("DELETE FROM admins WHERE username = ?", ADMIN_NAME);
    }
}
