/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.template;

import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationReport;
import com.liferay.cms.migration.web.internal.migration.reference.SearchResultsTemplateScriptRewriter;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.service.DDMTemplateLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * @author Albert Gomes Cabral
 */
public class SearchResultsWidgetTemplateMigrator {

	public SearchResultsWidgetTemplateMigrator(
		DDMTemplateLocalService ddmTemplateLocalService,
		GroupLocalService groupLocalService, Portal portal,
		SearchResultsTemplateScriptRewriter
			searchResultsTemplateScriptRewriter) {

		_ddmTemplateLocalService = ddmTemplateLocalService;
		_groupLocalService = groupLocalService;
		_portal = portal;
		_searchResultsTemplateScriptRewriter =
			searchResultsTemplateScriptRewriter;
	}

	public void migrate(CMSMigrationContext cmsMigrationContext) {
		Set<Long> groupIds = new LinkedHashSet<>();

		groupIds.add(cmsMigrationContext.getSourceGroupId());

		// The pages of a site commonly use the widget templates of the Global
		// site

		Group companyGroup = _groupLocalService.fetchCompanyGroup(
			cmsMigrationContext.getCompanyId());

		if (companyGroup != null) {
			groupIds.add(companyGroup.getGroupId());
		}

		long classNameId = _portal.getClassNameId(
			"com.liferay.portal.search.web.internal.result.display.context." +
				"SearchResultSummaryDisplayContext");
		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();

		for (long groupId : groupIds) {
			for (DDMTemplate ddmTemplate :
					_ddmTemplateLocalService.getTemplates(
						groupId, classNameId)) {

				try {
					_migrate(cmsMigrationContext, ddmTemplate);
				}
				catch (Exception exception) {
					cmsMigrationReport.addError(
						StringBundler.concat(
							"Unable to migrate the widget template ",
							CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate),
							": ", exception.getMessage()));
				}
			}
		}
	}

	private void _migrate(
			CMSMigrationContext cmsMigrationContext, DDMTemplate ddmTemplate)
		throws Exception {

		String script = ddmTemplate.getScript();

		Set<String> fieldNames =
			_searchResultsTemplateScriptRewriter.getFieldNames(script);

		if (fieldNames.isEmpty()) {
			return;
		}

		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();
		String messagePrefix =
			"The Search Results widget template " +
				CMSMigrationDDMTemplateUtil.getLabel(ddmTemplate);

		if (!CMSMigrationDDMTemplateUtil.isFreeMarker(ddmTemplate)) {
			_warnUnsupported(cmsMigrationReport, fieldNames, messagePrefix);

			return;
		}

		SearchResultsTemplateScriptRewriter.Result result =
			_searchResultsTemplateScriptRewriter.rewrite(script);

		String newScript = result.getScript();

		if (!newScript.equals(script)) {
			_ddmTemplateLocalService.updateTemplate(
				cmsMigrationContext.getUserId(), ddmTemplate.getTemplateId(),
				ddmTemplate.getClassPK(), ddmTemplate.getNameMap(),
				ddmTemplate.getDescriptionMap(), ddmTemplate.getType(),
				ddmTemplate.getMode(), ddmTemplate.getLanguage(), newScript,
				ddmTemplate.isCacheable(),
				cmsMigrationContext.getServiceContext());

			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, " was changed to read the localized search ",
					"fields of the object entries moved to the space"));
		}

		Set<String> unsupportedFieldNames = result.getUnsupportedFieldNames();

		if (!unsupportedFieldNames.isEmpty()) {
			_warnUnsupported(
				cmsMigrationReport, unsupportedFieldNames, messagePrefix);
		}
	}

	private void _warnUnsupported(
		CMSMigrationReport cmsMigrationReport, Set<String> fieldNames,
		String messagePrefix) {

		cmsMigrationReport.addWarning(
			StringBundler.concat(
				messagePrefix, " references ",
				StringUtil.merge(fieldNames, StringPool.COMMA_AND_SPACE),
				" in a way that cannot be changed automatically, so review it ",
				"because the object entries moved to the space only index ",
				"these search fields with a language ID suffix"));
	}

	private final DDMTemplateLocalService _ddmTemplateLocalService;
	private final GroupLocalService _groupLocalService;
	private final Portal _portal;
	private final SearchResultsTemplateScriptRewriter
		_searchResultsTemplateScriptRewriter;

}