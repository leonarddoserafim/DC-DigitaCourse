package com.digitacourse.api.web;

import com.digitacourse.api.service.InMemoryMailbox;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dev/mailbox")
@Profile({"dev", "test"})
public class DevMailboxController {

    private final InMemoryMailbox mailbox;

    public DevMailboxController(InMemoryMailbox mailbox) {
        this.mailbox = mailbox;
    }

    @GetMapping
    public List<InMemoryMailbox.MailMessage> messages(@RequestParam(required = false) String to) {
        if (to == null || to.isBlank()) {
            return mailbox.all();
        }
        InMemoryMailbox.MailMessage latest = mailbox.latestTo(to);
        return latest == null ? List.of() : List.of(latest);
    }
}
