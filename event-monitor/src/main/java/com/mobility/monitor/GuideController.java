package com.mobility.monitor;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 신규 개발자용 코드 템플릿 가이드.
 * /guide 는 정적 페이지(guide.html)를 보여주고, 가이드가 링크하는 실제 소스는
 * 빌드 때 static/guide-src 로 복사된 파일을 그대로 읽는다 (event-monitor/build.gradle 참고).
 */
@Controller
class GuideController {

    private static final String ROOT = "/static/guide-src/";

    private final List<String> files;

    GuideController() throws IOException {
        Resource[] resources = new PathMatchingResourcePatternResolver().getResources("classpath*:" + ROOT + "**/*");
        this.files = Arrays.stream(resources)
                .filter(Resource::isReadable)
                .map(this::relativePath)
                .filter(p -> p != null && !p.isEmpty() && !p.endsWith("/"))
                .distinct()
                .sorted()
                .toList();
    }

    @GetMapping({"/guide", "/guide/"})
    String guide() {
        return "forward:/guide.html";
    }

    /** 아키텍처 설명서 (AA 관점). 실제 코드 링크는 가이드와 같은 guide-src 를 쓴다. */
    @GetMapping({"/architecture", "/architecture/"})
    String architecture() {
        return "forward:/architecture.html";
    }

    /** 가이드에 묶인 소스 파일 목록 (경로는 저장소 루트 기준). */
    @GetMapping("/api/guide/files")
    @ResponseBody
    List<String> files() {
        return files;
    }

    private String relativePath(Resource resource) {
        try {
            String url = resource.getURL().toString();
            int at = url.lastIndexOf(ROOT);
            return at < 0 ? null : url.substring(at + ROOT.length());
        } catch (IOException e) {
            return null;
        }
    }
}
