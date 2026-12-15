/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.fragment;

import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationLayoutUtil;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationReport;
import com.liferay.cms.migration.web.internal.migration.reference.JournalArticleTagRewriter;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * @author Albert Gomes Cabral
 */
public class FragmentEntryMigrator {

	public FragmentEntryMigrator(
		FragmentEntryLinkLocalService fragmentEntryLinkLocalService,
		FragmentEntryLocalService fragmentEntryLocalService) {

		_fragmentEntryLinkLocalService = fragmentEntryLinkLocalService;
		_fragmentEntryLocalService = fragmentEntryLocalService;
	}

	public void migrate(CMSMigrationContext cmsMigrationContext) {
		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();
		Set<Long> fragmentEntryIds = new HashSet<>();

		for (Map.Entry<Long, String> entry : _descriptions.entrySet()) {
			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
					entry.getKey());

			if (fragmentEntryLink == null) {
				continue;
			}

			try {
				_migrate(
					cmsMigrationContext, entry.getValue(), fragmentEntryIds,
					fragmentEntryLink);
			}
			catch (Exception exception) {
				cmsMigrationReport.addError(
					StringBundler.concat(
						"Unable to migrate the fragment ",
						_getLabel(fragmentEntryLink), " on the page ",
						entry.getValue(), ": ", exception.getMessage()));
			}
		}

		_descriptions.clear();
	}

	public void registerLayout(Layout layout) {
		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
					layout.getGroupId(), layout.getPlid())) {

			String html = fragmentEntryLink.getHtml();

			if (fragmentEntryLink.isTypePortlet() || Validator.isNull(html) ||
				!html.contains("liferay_journal")) {

				continue;
			}

			_descriptions.put(
				fragmentEntryLink.getFragmentEntryLinkId(),
				CMSMigrationLayoutUtil.getDescription(layout));
		}
	}

	private String _getLabel(FragmentEntryLink fragmentEntryLink) {
		FragmentEntry fragmentEntry = fragmentEntryLink.fetchFragmentEntry();

		if (fragmentEntry == null) {
			return String.valueOf(fragmentEntryLink.getFragmentEntryLinkId());
		}

		return StringBundler.concat(
			"\"", fragmentEntry.getName(), "\" (",
			fragmentEntry.getFragmentEntryKey(), ")");
	}

	private void _migrate(
			CMSMigrationContext cmsMigrationContext, String description,
			Set<Long> fragmentEntryIds, FragmentEntryLink fragmentEntryLink)
		throws Exception {

		String html = _rewrite(
			cmsMigrationContext, fragmentEntryLink.getHtml());

		if (html == null) {
			return;
		}

		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();

		FragmentEntry fragmentEntry = fragmentEntryLink.fetchFragmentEntry();

		if ((fragmentEntry != null) &&
			fragmentEntryIds.add(fragmentEntry.getFragmentEntryId())) {

			try {
				_migrateFragmentEntry(cmsMigrationContext, fragmentEntry);
			}
			catch (Exception exception) {
				cmsMigrationReport.addWarning(
					StringBundler.concat(
						"Unable to update the fragment ",
						_getLabel(fragmentEntryLink),
						", so only the pages that use it were changed: ",
						exception.getMessage()));
			}
		}

		fragmentEntryLink.setHtml(html);
		fragmentEntryLink.setLastPropagationDate(new Date());

		fragmentEntryLink =
			_fragmentEntryLinkLocalService.updateFragmentEntryLink(
				fragmentEntryLink);

		cmsMigrationReport.addWarning(
			StringBundler.concat(
				"The fragment ", _getLabel(fragmentEntryLink), " on the page ",
				description, " displayed web content articles with their Web ",
				"Content templates and was changed to display the migrated ",
				"web content articles, so it must be reviewed"));
	}

	private void _migrateFragmentEntry(
			CMSMigrationContext cmsMigrationContext,
			FragmentEntry fragmentEntry)
		throws Exception {

		String html = _rewrite(cmsMigrationContext, fragmentEntry.getHtml());

		if (html == null) {
			return;
		}

		_fragmentEntryLocalService.updateFragmentEntry(
			cmsMigrationContext.getUserId(), fragmentEntry.getFragmentEntryId(),
			fragmentEntry.getFragmentCollectionId(), fragmentEntry.getName(),
			fragmentEntry.getCss(), html, fragmentEntry.getJs(),
			fragmentEntry.isCacheable(), fragmentEntry.getConfiguration(),
			fragmentEntry.getIcon(), fragmentEntry.getPreviewFileEntryId(),
			fragmentEntry.isReadOnly(), fragmentEntry.getTypeOptions(),
			WorkflowConstants.STATUS_APPROVED);
	}

	private String _rewrite(
		CMSMigrationContext cmsMigrationContext, String html) {

		JournalArticleTagRewriter.Result result =
			_journalArticleTagRewriter.rewrite(html);

		if (html.equals(result.getScript())) {
			return null;
		}

		return _journalArticleTagRewriter.setTemplateEntryIds(
			cmsMigrationContext.getDefaultTemplateEntryIds(),
			result.getScript(), cmsMigrationContext.getTemplateEntryIds());
	}

	private final Map<Long, String> _descriptions = new LinkedHashMap<>();
	private final FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;
	private final FragmentEntryLocalService _fragmentEntryLocalService;
	private final JournalArticleTagRewriter _journalArticleTagRewriter =
		new JournalArticleTagRewriter();

}