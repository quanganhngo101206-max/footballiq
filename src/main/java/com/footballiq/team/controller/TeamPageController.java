
package com.footballiq.team.controller;

import com.footballiq.follow.dto.FollowedTeamResponse;
import com.footballiq.follow.service.FollowService;
import com.footballiq.common.time.UserTimezoneResolver;
import com.footballiq.team.service.TeamService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class TeamPageController {

    private final TeamService teamService;
    private final FollowService followService;
    private final UserTimezoneResolver userTimezoneResolver;

    public TeamPageController(
            TeamService teamService,
            FollowService followService,
            UserTimezoneResolver userTimezoneResolver
    ) {
        this.teamService = teamService;
        this.followService = followService;
        this.userTimezoneResolver = userTimezoneResolver;
    }

    @GetMapping("/teams")
    public String teams(
            @RequestParam(required = false) String search,
            Model model,
            Authentication authentication
    ) {
        model.addAttribute("teams", teamService.getTeams(search));
        model.addAttribute("search", search);

        boolean loggedIn = isLoggedIn(authentication);
        model.addAttribute("loggedIn", loggedIn);

        List<Long> followedTeamIds = loggedIn
                ? followService.getFollowedTeams(authentication.getName())
                .stream()
                .map(FollowedTeamResponse::teamId)
                .toList()
                : List.of();

        model.addAttribute("followedTeamIds", followedTeamIds);

        return "teams/list";
    }

    @GetMapping("/teams/{teamId}")
    public String teamDetail(
            @PathVariable Long teamId,
            Model model,
            Authentication authentication
    ) {
        model.addAttribute(
                "team",
                teamService.getTeamProfile(teamId, userTimezoneResolver.resolve(authentication))
        );

        boolean loggedIn = isLoggedIn(authentication);
        model.addAttribute("loggedIn", loggedIn);

        boolean followed = loggedIn
                && followService.getFollowedTeams(authentication.getName())
                .stream()
                .anyMatch(item -> item.teamId().equals(teamId));

        model.addAttribute("followed", followed);

        return "teams/detail";
    }

    @GetMapping("/teams/followed")
    public String followedTeams(Authentication authentication, Model model) {
        model.addAttribute(
                "teams",
                followService.getFollowedTeams(authentication.getName())
        );

        return "teams/followed";
    }

    @PostMapping("/teams/{teamId}/follow")
    public String followTeam(
            @PathVariable Long teamId,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        followService.followTeam(authentication.getName(), teamId);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Đã thêm đội bóng vào danh sách theo dõi."
        );

        return "redirect:/teams/" + teamId;
    }

    @PostMapping("/teams/{teamId}/unfollow")
    public String unfollowTeam(
            @PathVariable Long teamId,
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        followService.unfollowTeam(authentication.getName(), teamId);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Đã bỏ theo dõi đội bóng."
        );

        return "redirect:/teams/" + teamId;
    }

    private boolean isLoggedIn(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName());
    }
}
