<#function getSearchDocumentLocalizedValue document fieldName>
	<#list [locale.toString(), document.get("defaultLanguageId")] as languageId>
		<#local value = document.get(fieldName + "_" + languageId)!"" />

		<#if value?has_content>
			<#return value />
		</#if>
	</#list>

	<#return document.get(fieldName)!"" />
</#function>