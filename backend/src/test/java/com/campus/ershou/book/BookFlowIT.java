package com.campus.ershou.book;

import com.campus.ershou.admin.AdminAccount;
import com.campus.ershou.admin.AdminMapper;
import com.campus.ershou.common.util.StudentNoHasher;
import com.campus.ershou.order.OrderMapper;
import com.campus.ershou.order.OrderRecord;
import com.campus.ershou.user.UserEntity;
import com.campus.ershou.user.UserMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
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
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
class BookFlowIT {

    private static final String SELLER_NO = "91003101";
    private static final String BUYER_NO = "91003102";
    private static final String SELLER_EMAIL = "book-seller@example.com";
    private static final String BUYER_EMAIL = "book-buyer@example.com";
    private static final String ADMIN_NAME = "book_admin_it";
    private static final Path FILE_DIR = Path.of(System.getProperty("java.io.tmpdir"), "campus-ershou-book-it-files");
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final AtomicReference<String> UPSTREAM_BODY = new AtomicReference<>("{\"choices\":[{\"message\":{\"content\":\"\"}}]}");
    private static final AtomicInteger UPSTREAM_CALLS = new AtomicInteger();
    private static final HttpServer UPSTREAM = startUpstream();

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("app.file.dir", FILE_DIR::toString);
        registry.add("app.book.sync", () -> "true");
        registry.add("app.ai.enabled", () -> "true");
        registry.add("app.ai.api-key", () -> "test-key");
        registry.add("app.ai.base-url", () -> "http://127.0.0.1:" + UPSTREAM.getAddress().getPort() + "/v1");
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
    private OrderMapper orderMapper;
    @Autowired
    private BookSnapshotService bookSnapshots;
    @Autowired
    private StudentNoHasher hasher;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private long sellerId;
    private long buyerId;

    @BeforeEach
    void setUp() throws Exception {
        cleanup();
        UPSTREAM_CALLS.set(0);
        reply("");
        sellerId = insertUser(SELLER_NO, "book_seller", SELLER_EMAIL);
        buyerId = insertUser(BUYER_NO, "book_buyer", BUYER_EMAIL);
        AdminAccount admin = new AdminAccount();
        admin.setUsername(ADMIN_NAME);
        admin.setEmail("book-admin@example.com");
        admin.setPasswordHash(passwordEncoder.encode("AdminTest-1234"));
        admin.setStatus("ACTIVE");
        admin.setMustChangePassword(false);
        admin.setTokenVersion(1);
        adminMapper.insert(admin);
    }

    @AfterEach
    void tearDown() throws Exception {
        cleanup();
    }

    @Test
    void darkPhotoIsRejectedBeforeTheModel() throws Exception {
        String token = login(SELLER_NO);
        int calls = UPSTREAM_CALLS.get();
        String dark = upload(token, darkJpeg());
        String cover = upload(token, bookJpeg("cover.jpg"));
        String spine = upload(token, bookJpeg("spine.jpg"));
        String copyright = upload(token, bookJpeg("copyright.jpg"));
        mockMvc.perform(post("/api/books/assessments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookKind":"TEXTBOOK","title":"高等数学","photos":[
                                  {"fileId":"%s","role":"COVER"},
                                  {"fileId":"%s","role":"SPINE"},
                                  {"fileId":"%s","role":"INNER"},
                                  {"fileId":"%s","role":"COPYRIGHT"}
                                ]}
                                """.formatted(cover, spine, dark, copyright)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.data.fieldErrors[0].message").value(org.hamcrest.Matchers.containsString("过暗")));
        assertThat(UPSTREAM_CALLS.get()).isEqualTo(calls);
    }

    @Test
    void ordinaryPublishCannotUseTheBooksCategory() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].icon").value("books"))
                .andExpect(jsonPath("$.data.list[0].book").value(true))
                .andExpect(jsonPath("$.data.list[1].book").value(false));
        String seller = login(SELLER_NO);
        String fileId = upload(seller, bookJpeg("plain.jpg"));
        String body = """
                {"title":"普通发布","description":"不是纸质书评估","categoryId":%s,"condition":"GOOD","price":1500,
                 "imageFileIds":["%s"],"meetupBuildingId":1}
                """;
        mockMvc.perform(post("/api/goods")
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted(1, fileId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.fieldErrors[0].field").value("categoryId"))
                .andExpect(jsonPath("$.data.fieldErrors[0].message").value(org.hamcrest.Matchers.containsString("成色评估")));
        MvcResult created = mockMvc.perform(post("/api/goods")
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted(2, fileId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.book").value(nullValue()))
                .andExpect(jsonPath("$.data.category.book").value(false))
                .andReturn();
        int goodsId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");
        mockMvc.perform(put("/api/goods/" + goodsId)
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.formatted(1, fileId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.fieldErrors[0].field").value("categoryId"));
    }

    @Test
    void sellerConfirmsCappedGradeAndBuyersCanFilterIt() throws Exception {
        reply("""
                {"isBook":true,"blankPage":false,"grade":"A","confidence":90,
                 "observation":"内页左上角有折痕。","defects":[{"role":"INNER","type":"FOLDED_CORNER","x":100,"y":120,"width":200,"height":80}]}
                """);
        String seller = login(SELLER_NO);
        String buyer = login(BUYER_NO);
        long assessmentId = assess(seller, "高等数学");
        mockMvc.perform(get("/api/books/assessments/" + assessmentId).header("Authorization", "Bearer " + seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.grade").value("B"))
                .andExpect(jsonPath("$.data.gradeCapped").value(true))
                .andExpect(jsonPath("$.data.hint").value("内页左上角有折痕。"))
                .andExpect(jsonPath("$.data.defects[0].type").value("FOLDED_CORNER"));

        mockMvc.perform(post("/api/books/price-range")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"高等数学\",\"grade\":\"B\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(true))
                .andExpect(jsonPath("$.data.priceFloor").value(800))
                .andExpect(jsonPath("$.data.priceCeiling").value(2000))
                .andExpect(jsonPath("$.data.disclaimer").value("仅供参考，不改标价"));

        MvcResult published = mockMvc.perform(post("/api/books/goods")
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publishJson(assessmentId, "B", "1500")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.condition").value("GOOD"))
                .andExpect(jsonPath("$.data.book.grade").value("B"))
                .andExpect(jsonPath("$.data.book.gradeSource").value("MODEL_CONFIRMED"))
                .andExpect(jsonPath("$.data.book.disclaimer").value("以下为卖家确认的成色"))
                .andExpect(jsonPath("$.data.book.isbn").value("9787040396638"))
                .andExpect(jsonPath("$.data.images[0].role").value("COVER"))
                .andReturn();
        Number goodsId = JsonPath.read(published.getResponse().getContentAsString(), "$.data.id");
        String innerId = JsonPath.read(published.getResponse().getContentAsString(), "$.data.images[2].fileId");

        mockMvc.perform(get("/api/goods?bookGrade=B").header("Authorization", "Bearer " + buyer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.list[0].id").value(goodsId.intValue()))
                .andExpect(jsonPath("$.data.list[0].bookGrade").value("B"));
        mockMvc.perform(get("/api/goods?bookGrade=A").header("Authorization", "Bearer " + buyer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0));

        mockMvc.perform(post("/api/books/goods")
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publishJson(assessmentId, "B", "1600")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOK_ASSESSMENT_USED"));

        String admin = adminToken();
        mockMvc.perform(post("/api/admin/book-assessments/" + assessmentId + "/inspect")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"抽检通过，折角与照片一致\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.inspectNote").value("抽检通过，折角与照片一致"));

        mockMvc.perform(delete("/api/books/goods/" + goodsId + "/images/" + innerId)
                        .header("Authorization", "Bearer " + seller))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("OFF_SHELF"));
    }

    @Test
    void lowConfidenceIsSellerReportedAndDisputeDoesNotChangeTheOrder() throws Exception {
        reply("""
                {"isBook":true,"blankPage":false,"grade":"A","confidence":20,"defects":[]}
                """);
        String seller = login(SELLER_NO);
        String buyer = login(BUYER_NO);
        long assessmentId = assess(seller, "线性代数");
        mockMvc.perform(get("/api/books/assessments/" + assessmentId).header("Authorization", "Bearer " + seller))
                .andExpect(jsonPath("$.data.grade").value(nullValue()))
                .andExpect(jsonPath("$.data.lowConfidence").value(true));
        MvcResult published = mockMvc.perform(post("/api/books/goods")
                        .header("Authorization", "Bearer " + seller)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(publishJson(assessmentId, "C", "900").replace("高等数学", "线性代数")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.book.gradeSource").value("SELLER_REPORTED"))
                .andExpect(jsonPath("$.data.book.disclaimer").value("以下为卖家自报的成色"))
                .andReturn();
        long goodsId = ((Number) JsonPath.read(published.getResponse().getContentAsString(), "$.data.id")).longValue();
        long orderId = completedOrder(goodsId);
        bookSnapshots.onCompleted(orderId, goodsId);

        int calls = UPSTREAM_CALLS.get();
        mockMvc.perform(post("/api/orders/" + orderId + "/book-disputes")
                        .header("Authorization", "Bearer " + buyer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"内页和声明对不上\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.suggestion").value("INSUFFICIENT"))
                .andExpect(jsonPath("$.data.snapshot.grade").value("C"));
        assertThat(UPSTREAM_CALLS.get()).isEqualTo(calls);
        assertThat(orderStatus(orderId)).isEqualTo("COMPLETED");
        assertThat(orderAmount(orderId)).isEqualTo(900);
    }

    private long assess(String token, String title) throws Exception {
        String cover = upload(token, bookJpeg("cover.jpg"));
        String spine = upload(token, bookJpeg("spine.jpg"));
        String inner = upload(token, bookJpeg("inner.jpg"));
        String copyright = upload(token, bookJpeg("copyright.jpg"));
        MvcResult result = mockMvc.perform(post("/api/books/assessments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"bookKind":"TEXTBOOK","title":"%s","photos":[
                                  {"fileId":"%s","role":"COVER"},
                                  {"fileId":"%s","role":"SPINE"},
                                  {"fileId":"%s","role":"INNER"},
                                  {"fileId":"%s","role":"COPYRIGHT"}
                                ]}
                                """.formatted(title, cover, spine, inner, copyright)))
                .andExpect(status().isOk())
                .andReturn();
        return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.data.assessmentId")).longValue();
    }

    private static String publishJson(long assessmentId, String grade, String price) {
        return """
                {"assessmentId":%d,"title":"高等数学","description":"教材，有少量折角","bookKind":"TEXTBOOK",
                 "edition":"第七版","isbn":"978-7-04-039663-8","grade":"%s","price":%s,
                 "meetupBuildingId":1,"aliases":["高数"],"tradeNote":"宿舍楼下"}
                """.formatted(assessmentId, grade, price);
    }

    private long completedOrder(long goodsId) {
        OrderRecord order = new OrderRecord();
        order.setOrderNo("OB" + System.nanoTime());
        order.setBuyerId(buyerId);
        order.setSellerId(sellerId);
        order.setGoodsId(goodsId);
        order.setStatus("COMPLETED");
        order.setAmount(900);
        order.setQuantity(1);
        order.setGoodsTitle("线性代数");
        order.setGoodsDescription("教材");
        order.setGoodsCategoryId(1L);
        order.setGoodsCategoryName("教材书籍");
        order.setGoodsCondition("FAIR");
        order.setGoodsPrice(900);
        order.setGoodsImagesJson("[]");
        order.setExpireAt(LocalDateTime.now());
        orderMapper.insert(order);
        jdbc.update("UPDATE orders SET completed_at = CURRENT_TIMESTAMP(3) WHERE id = ?", order.getId());
        return order.getId();
    }

    private String orderStatus(long orderId) {
        return jdbc.queryForObject("SELECT status FROM orders WHERE id = ?", String.class, orderId);
    }

    private int orderAmount(long orderId) {
        return jdbc.queryForObject("SELECT amount FROM orders WHERE id = ?", Integer.class, orderId);
    }

    private String adminToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/admin/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"AdminTest-1234"}
                                """.formatted(ADMIN_NAME)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private String login(String studentNo) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"studentNo":"%s","password":"FlowTest-1"}
                                """.formatted(studentNo)))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.token");
    }

    private String upload(String token, MockMultipartFile file) throws Exception {
        MvcResult result = mockMvc.perform(multipart("/api/files")
                        .file(file)
                        .param("purpose", "GOODS")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.data.fileId");
    }

    private long insertUser(String studentNo, String username, String email) {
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
        return user.getId();
    }

    private void cleanup() throws Exception {
        jdbc.update("""
                DELETE df FROM book_dispute_files df
                INNER JOIN book_disputes d ON d.id = df.dispute_id
                INNER JOIN users u ON u.id = d.opener_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE d FROM book_disputes d
                INNER JOIN users u ON u.id = d.opener_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE s FROM book_snapshots s
                INNER JOIN goods g ON g.id = s.goods_id
                INNER JOIN users u ON u.id = g.seller_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE d FROM book_defects d
                INNER JOIN book_assessments a ON a.id = d.assessment_id
                INNER JOIN users u ON u.id = a.seller_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE p FROM book_assessment_photos p
                INNER JOIN book_assessments a ON a.id = p.assessment_id
                INNER JOIN users u ON u.id = a.seller_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE l FROM book_listings l
                INNER JOIN goods g ON g.id = l.goods_id
                INNER JOIN users u ON u.id = g.seller_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE a FROM book_assessments a
                INNER JOIN users u ON u.id = a.seller_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE n FROM notifications n
                INNER JOIN users u ON u.id = n.user_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE e FROM order_events e
                INNER JOIN orders o ON o.id = e.order_id
                INNER JOIN users u ON u.id = o.buyer_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE o FROM orders o
                INNER JOIN users u ON u.id = o.buyer_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE a FROM audit_logs a
                INNER JOIN users u ON u.id = a.user_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE ga FROM goods_aliases ga
                INNER JOIN goods g ON g.id = ga.goods_id
                INNER JOIN users u ON u.id = g.seller_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE gi FROM goods_images gi
                INNER JOIN goods g ON g.id = gi.goods_id
                INNER JOIN users u ON u.id = g.seller_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE g FROM goods g
                INNER JOIN users u ON u.id = g.seller_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("""
                DELETE sf FROM stored_files sf
                INNER JOIN users u ON u.id = sf.owner_id
                WHERE u.email IN (?, ?)
                """, SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("DELETE FROM users WHERE email IN (?, ?)", SELLER_EMAIL, BUYER_EMAIL);
        jdbc.update("DELETE FROM admins WHERE username = ?", ADMIN_NAME);
        if (Files.isDirectory(FILE_DIR)) {
            try (var paths = Files.walk(FILE_DIR)) {
                paths.sorted((a, b) -> b.compareTo(a)).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (Exception ignored) {
                        // 测试目录清不掉不影响断言
                    }
                });
            }
        }
    }

    private static MockMultipartFile bookJpeg(String name) throws Exception {
        return jpeg(name, Color.WHITE, true);
    }

    private static MockMultipartFile darkJpeg() throws Exception {
        return jpeg("dark.jpg", new Color(8, 8, 8), false);
    }

    private static MockMultipartFile jpeg(String name, Color fill, boolean lines) throws Exception {
        BufferedImage image = new BufferedImage(240, 320, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(fill);
        graphics.fillRect(0, 0, 240, 320);
        if (lines) {
            graphics.setColor(Color.BLACK);
            graphics.fillRect(8, 8, 224, 18);
            for (int y = 40; y < 300; y += 8) {
                graphics.drawLine(28, y, 210, y);
            }
        }
        graphics.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", out);
        return new MockMultipartFile("file", name, "image/jpeg", out.toByteArray());
    }

    private static void reply(String modelText) throws Exception {
        ObjectNode message = JSON.createObjectNode();
        message.put("content", modelText);
        ObjectNode choice = JSON.createObjectNode();
        choice.set("message", message);
        ObjectNode root = JSON.createObjectNode();
        root.putArray("choices").add(choice);
        UPSTREAM_BODY.set(JSON.writeValueAsString(root));
    }

    private static HttpServer startUpstream() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/v1/chat/completions", exchange -> {
                exchange.getRequestBody().readAllBytes();
                UPSTREAM_CALLS.incrementAndGet();
                byte[] body = UPSTREAM_BODY.get().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            ExecutorService pool = Executors.newCachedThreadPool(task -> {
                Thread thread = new Thread(task, "book-it-upstream");
                thread.setDaemon(true);
                return thread;
            });
            server.setExecutor(pool);
            server.start();
            return server;
        } catch (Exception ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    @AfterAll
    static void stopUpstream() {
        UPSTREAM.stop(0);
    }
}
