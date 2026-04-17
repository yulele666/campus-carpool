package com.example.campuscarpool.controller;
import com.example.campuscarpool.entity.Message;
import com.example.campuscarpool.service.*;
import com.example.campuscarpool.dto.CarpoolSearchDTO;
import com.example.campuscarpool.dto.CarpoolListDTO;
import com.example.campuscarpool.entity.Carpool;
import com.example.campuscarpool.entity.Review;
import com.example.campuscarpool.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class PageController {

    @Autowired
    private UserService userService;

    @Autowired
    private CarpoolService carpoolService;

    @Autowired
    private ReviewService reviewService;  // 移到类内部

    // 首页
    @GetMapping("/")
    public String index(Model model) {
        // 获取所有正在招募的拼车
        List<CarpoolListDTO> carpoolList = carpoolService.getActiveListWithDriver();
        model.addAttribute("carpoolList", carpoolList);
        // 添加一个空的搜索对象，避免页面报错
        model.addAttribute("search", new CarpoolSearchDTO());
        return "index";
    }

    // 我的行程页面
    @GetMapping("/my-trips")
    public String myTrips(Model model) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);

        // 我发布的拼车
        List<Carpool> driverCarpools = carpoolService.getByDriverId(currentUser.getId());
        // 我加入的拼车
        List<CarpoolListDTO> passengerCarpools = carpoolService.getJoinedCarpools(currentUser.getId());

        model.addAttribute("driverCarpools", driverCarpools);
        model.addAttribute("passengerCarpools", passengerCarpools);
        return "my-trips";
    }

    // 发布拼车页面
    @GetMapping("/publish")
    public String publish() {
        return "publish";
    }

    // 发布拼车提交
    @PostMapping("/publish")
    public String doPublish(@RequestParam String fromPlace,
                            @RequestParam String toPlace,
                            @RequestParam String departTime,
                            @RequestParam Integer seatsTotal,
                            @RequestParam(required = false) Double price,
                            @RequestParam(required = false) String remark,
                            Model model) {
        try {
            String username = SecurityContextHolder.getContext().getAuthentication().getName();
            User currentUser = userService.findByUsername(username);

            Carpool carpool = new Carpool();
            carpool.setDriverId(currentUser.getId());
            carpool.setFromPlace(fromPlace);
            carpool.setToPlace(toPlace);
            carpool.setDepartTime(LocalDateTime.parse(departTime, DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            carpool.setSeatsTotal(seatsTotal);
            carpool.setPrice(price != null ? java.math.BigDecimal.valueOf(price) : null);
            carpool.setRemark(remark);

            boolean success = carpoolService.publish(carpool);
            if (success) {
                return "redirect:/";
            } else {
                model.addAttribute("error", "发布失败");
                return "publish";
            }
        } catch (Exception e) {
            e.printStackTrace();
            model.addAttribute("error", "发布失败：" + e.getMessage());
            return "publish";
        }
    }

    // 拼车详情页面
    @GetMapping("/detail/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        System.out.println("=== 进入详情页 ===");
        System.out.println("请求的拼车ID: " + id);

        // 改用 getDetailWithMap 获取带地图信息的数据
        CarpoolListDTO carpool = carpoolService.getDetailWithMap(id);

        System.out.println("查询结果: " + carpool);

        if (carpool == null) {
            System.out.println("拼车不存在，返回首页");
            return "redirect:/";
        }

        System.out.println("出发地: " + carpool.getFromPlace());
        System.out.println("目的地: " + carpool.getToPlace());
        System.out.println("剩余座位: " + carpool.getSeatsLeft());
        System.out.println("总座位: " + carpool.getSeatsTotal());
        System.out.println("发起人ID: " + carpool.getDriverId());

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        System.out.println("当前登录用户: " + username);

        User currentUser = userService.findByUsername(username);
        System.out.println("当前用户ID: " + currentUser.getId());

        boolean isDriver = currentUser.getId().equals(carpool.getDriverId());
        System.out.println("是否是发起人: " + isDriver);

        // 添加：检查是否已收藏
        boolean isFavorited = favoriteService.isFavorited(currentUser.getId(), id);
        System.out.println("是否已收藏: " + isFavorited);

        model.addAttribute("carpool", carpool);
        model.addAttribute("isDriver", isDriver);
        model.addAttribute("favorited", isFavorited);  // 添加这一行
        return "detail";
    }
    // 加入拼车
    @PostMapping("/join/{id}")
    public String join(@PathVariable Integer id, Model model) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);

        boolean success = carpoolService.joinCarpool(id, currentUser.getId());
        if (success) {
            model.addAttribute("message", "加入成功！");
            model.addAttribute("messageType", "success");
        } else {
            model.addAttribute("message", "加入失败，可能座位已满或您已加入");
            model.addAttribute("messageType", "error");
        }
        return "redirect:/detail/" + id;
    }

    // 取消拼车
    @PostMapping("/cancel/{id}")
    public String cancel(@PathVariable Integer id, Model model) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);

        Carpool carpool = carpoolService.getById(id);
        if (carpool == null || !carpool.getDriverId().equals(currentUser.getId())) {
            model.addAttribute("message", "无权限取消");
            model.addAttribute("messageType", "error");
        } else {
            carpoolService.cancel(id);
            model.addAttribute("message", "拼车已取消");
            model.addAttribute("messageType", "success");
        }
        return "redirect:/";
    }

    // 评价页面
    @GetMapping("/review/{carpoolId}/{userId}")
    public String reviewPage(@PathVariable Integer carpoolId,
                             @PathVariable Integer userId,
                             Model model) {
        CarpoolListDTO carpool = carpoolService.getDetailById(carpoolId);
        if (carpool == null) {
            return "redirect:/my-trips";
        }
        model.addAttribute("carpool", carpool);
        model.addAttribute("toUserId", userId);
        return "review";
    }

    // 提交评价
    @PostMapping("/review/submit")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> submitReview(@RequestBody Map<String, Object> data) {
        Map<String, Object> result = new HashMap<>();

        try {
            Integer carpoolId = (Integer) data.get("carpoolId");
            Integer toUserId = (Integer) data.get("toUserId");
            Integer rating = (Integer) data.get("rating");
            String content = (String) data.get("content");

            String username = SecurityContextHolder.getContext().getAuthentication().getName();
            User currentUser = userService.findByUsername(username);

            Review review = new Review();
            review.setCarpoolId(carpoolId);
            review.setFromUserId(currentUser.getId());
            review.setToUserId(toUserId);
            review.setRating(rating);
            review.setContent(content);

            boolean success = reviewService.addReview(review);
            result.put("success", success);
            if (!success) {
                result.put("message", "您已经评价过此行程了");
            }
        } catch (Exception e) {
            e.printStackTrace();
            result.put("success", false);
            result.put("message", "评价失败");
        }
        return ResponseEntity.ok(result);
    }

    // 登录页面
    @GetMapping("/login")
    public String login() {
        return "login";
    }

    // 注册页面
    @GetMapping("/register")
    public String register() {
        return "register";
    }

    // 注册提交
    @PostMapping("/register")
    public String doRegister(@RequestParam String username,
                             @RequestParam String password,
                             @RequestParam String confirmPassword,
                             @RequestParam(required = false) String email,
                             @RequestParam(required = false) String phone,
                             @RequestParam(required = false) String realName,
                             @RequestParam(required = false) String studentId,
                             Model model) {

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "两次输入的密码不一致");
            return "register";
        }

        if (username.length() < 3 || username.length() > 20) {
            model.addAttribute("error", "用户名长度应为3-20个字符");
            return "register";
        }

        if (password.length() < 6) {
            model.addAttribute("error", "密码长度至少6位");
            return "register";
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail(email);
        user.setPhone(phone);
        user.setRealName(realName);
        user.setStudentId(studentId);

        boolean success = userService.register(user);
        if (success) {
            model.addAttribute("success", "注册成功！请登录");
            return "login";
        } else {
            model.addAttribute("error", "用户名已存在");
            return "register";
        }
    }

    // 出发（发起人操作）
    @PostMapping("/start/{id}")
    public String startTrip(@PathVariable Integer id, Model model) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);

        Carpool carpool = carpoolService.getById(id);
        if (carpool == null || !carpool.getDriverId().equals(currentUser.getId())) {
            model.addAttribute("message", "无权限操作");
            model.addAttribute("messageType", "error");
        } else if (carpool.getStatus() != 1) {
            model.addAttribute("message", "只有已成团的拼车才能出发");
            model.addAttribute("messageType", "error");
        } else {
            // 更新状态为已出发(2)
            carpoolService.updateStatus(id, 2);
            model.addAttribute("message", "已出发，祝您旅途愉快！");
            model.addAttribute("messageType", "success");
        }
        return "redirect:/my-trips";
    }

    // 完成行程（发起人操作）
    @PostMapping("/complete/{id}")
    public String completeTrip(@PathVariable Integer id, Model model) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);

        boolean success = carpoolService.completeTrip(id, currentUser.getId());
        if (success) {
            model.addAttribute("message", "行程已完成，现在可以互相评价了");
            model.addAttribute("messageType", "success");
        } else {
            model.addAttribute("message", "操作失败");
            model.addAttribute("messageType", "error");
        }
        return "redirect:/my-trips";
    }
    // 搜索拼车
    @GetMapping("/search")
    public String search(@ModelAttribute CarpoolSearchDTO searchDTO, Model model) {
        List<CarpoolListDTO> carpoolList = carpoolService.searchCarpool(searchDTO);
        model.addAttribute("carpoolList", carpoolList);
        model.addAttribute("search", searchDTO);
        return "index";
    }


    @Autowired
    private MessageService messageService;

    // 消息中心
    @GetMapping("/messages")
    public String messages(Model model) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);

        List<Message> messages = messageService.getAllMessages(currentUser.getId());
        model.addAttribute("messages", messages);
        return "messages";
    }

    // 标记消息已读
    @PostMapping("/message/read/{id}")
    @ResponseBody
    public ResponseEntity<?> markRead(@PathVariable Integer id) {
        messageService.markAsRead(id);
        return ResponseEntity.ok().build();
    }

    // 标记所有消息已读
    @PostMapping("/message/read/all")
    @ResponseBody
    public ResponseEntity<?> markAllRead() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);
        messageService.markAllAsRead(currentUser.getId());
        return ResponseEntity.ok().build();
    }

    @Autowired
    private FavoriteService favoriteService;

    // 添加收藏
    @PostMapping("/favorite/add/{id}")
    public String addFavorite(@PathVariable Integer id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);
        favoriteService.addFavorite(currentUser.getId(), id);
        return "redirect:/detail/" + id;
    }

    // 取消收藏
    @PostMapping("/favorite/remove/{id}")
    public String removeFavorite(@PathVariable Integer id) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);
        favoriteService.removeFavorite(currentUser.getId(), id);
        return "redirect:/detail/" + id;
    }

    // 我的收藏页面
    @GetMapping("/favorites")
    public String favorites(Model model) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.findByUsername(username);

        List<Integer> favoriteIds = favoriteService.getFavoriteCarpoolIds(currentUser.getId());
        List<CarpoolListDTO> carpoolList = carpoolService.getCarpoolsByIds(favoriteIds);

        model.addAttribute("carpoolList", carpoolList);
        return "favorites";
    }

}