package com.zzyl.nursing.controller.member;

import com.zzyl.common.core.controller.BaseController;
import com.zzyl.common.core.domain.R;
import com.zzyl.common.core.page.TableDataInfo;
import com.zzyl.nursing.domain.NursingProject;
import com.zzyl.nursing.service.INursingProjectService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/member/orders/project")
public class MemberNursingProjectController extends BaseController {
    private final INursingProjectService nursingProjectService;

    public MemberNursingProjectController(INursingProjectService nursingProjectService) {
        this.nursingProjectService = nursingProjectService;
    }

    @GetMapping("/page")
    public TableDataInfo<List<NursingProject>> page(NursingProject nursingProject) {
        nursingProject.setStatus(1);
        startPage();
        return getDataTable(nursingProjectService.selectNursingProjectList(nursingProject));
    }

    @GetMapping("/{id}")
    public R<NursingProject> detail(@PathVariable Long id) {
        return R.ok(nursingProjectService.selectNursingProjectById(id));
    }
}
